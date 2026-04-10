package com.yaman.reliable.subsystem.taskqueue.jpa;

import com.yaman.reliable.subsystem.core.CommandSubsystemException;
import com.yaman.reliable.subsystem.core.DuplicateIdempotencyKeyException;
import com.yaman.reliable.subsystem.core.IdempotencyDuplicateBehavior;
import com.yaman.reliable.subsystem.core.payload.PayloadStorage;
import com.yaman.reliable.subsystem.taskqueue.EnqueueTaskRequest;
import com.yaman.reliable.subsystem.taskqueue.TaskJobStatus;
import com.yaman.reliable.subsystem.taskqueue.TaskQueueClient;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.Optional;

public class DefaultTaskQueueClient implements TaskQueueClient {

    private final TaskJobRepository repository;
    private final PayloadStorage payloadStorage;
    private final TaskQueueSettings settings;
    private final TransactionTemplate transactionTemplate;
    private final Counter enqueuedCounter;
    private final Counter duplicateCounter;

    public DefaultTaskQueueClient(
            TaskJobRepository repository,
            PayloadStorage payloadStorage,
            TaskQueueSettings settings,
            TransactionTemplate transactionTemplate,
            MeterRegistry meterRegistry) {
        this.repository = repository;
        this.payloadStorage = payloadStorage;
        this.settings = settings;
        this.transactionTemplate = transactionTemplate;
        this.enqueuedCounter = meterRegistry.counter("subsystem.task.queue.enqueued");
        this.duplicateCounter = meterRegistry.counter("subsystem.task.queue.idempotency.duplicate");
    }

    @Override
    @Transactional
    public long enqueue(EnqueueTaskRequest request) {
        return enqueue(request, IdempotencyDuplicateBehavior.ERROR);
    }

    @Override
    @Transactional
    public long enqueue(EnqueueTaskRequest request, IdempotencyDuplicateBehavior duplicateBehavior) {
        return persistJob(request, duplicateBehavior);
    }

    @Override
    public void enqueueAfterCommit(EnqueueTaskRequest request) {
        enqueueAfterCommit(request, IdempotencyDuplicateBehavior.ERROR);
    }

    @Override
    public void enqueueAfterCommit(EnqueueTaskRequest request, IdempotencyDuplicateBehavior duplicateBehavior) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            if (settings.missingTransactionBehavior() == TaskQueueSettings.MissingTransactionBehavior.FAIL) {
                throw new CommandSubsystemException("No active transaction for enqueueAfterCommit");
            }
            transactionTemplate.executeWithoutResult(status -> persistJob(request, duplicateBehavior));
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                transactionTemplate.executeWithoutResult(status -> persistJob(request, duplicateBehavior));
            }
        });
    }

    private long persistJob(EnqueueTaskRequest request, IdempotencyDuplicateBehavior duplicateBehavior) {
        String tenantKey = request.tenantId() == null || request.tenantId().isBlank() ? "" : request.tenantId().trim();
        if (request.idempotencyKey() != null && !request.idempotencyKey().isBlank()) {
            Optional<TaskJobEntity> existing = repository.findByQueueNameAndTenantKeyAndIdempotencyKey(
                    request.queueName(), tenantKey, request.idempotencyKey());
            if (existing.isPresent()) {
                duplicateCounter.increment();
                return switch (duplicateBehavior) {
                    case RETURN_EXISTING -> existing.get().getId();
                    case NOOP -> existing.get().getId();
                    case ERROR -> throw new DuplicateIdempotencyKeyException(
                            "Duplicate idempotency key for queue=" + request.queueName() + " tenant=" + tenantKey);
                };
            }
        }

        TaskJobEntity e = new TaskJobEntity();
        e.setQueueName(request.queueName());
        e.setTenantKey(tenantKey);
        e.setPartitionKey(request.partitionKey());
        e.setIdempotencyKey(request.idempotencyKey());
        e.setType(request.type());
        e.setStatus(TaskJobStatus.PENDING);
        e.setSchemaVersion(request.schemaVersion());
        e.setPriority(request.priority());
        e.setDeadlineAt(request.deadlineAt());
        e.setMaxAttempts(request.maxAttempts());
        e.setNextRunAt(Instant.now());
        e.setTraceId(request.tracingIds().traceId());
        e.setCorrelationId(request.tracingIds().correlationId());
        e.setCausationId(request.tracingIds().causationId());
        e.setCreatedAt(Instant.now());
        e.setUpdatedAt(Instant.now());

        byte[] payload = request.payload();
        if (payload.length <= settings.effectiveMaxInlinePayloadBytes()) {
            e.setPayloadInline(payload);
        } else {
            String ref = payloadStorage.store(payload);
            e.setPayloadRef(ref);
        }

        try {
            TaskJobEntity saved = repository.save(e);
            enqueuedCounter.increment();
            return saved.getId();
        } catch (DataIntegrityViolationException ex) {
            if (request.idempotencyKey() != null && !request.idempotencyKey().isBlank()) {
                return repository
                        .findByQueueNameAndTenantKeyAndIdempotencyKey(
                                request.queueName(), tenantKey, request.idempotencyKey())
                        .map(existing -> switch (duplicateBehavior) {
                            case RETURN_EXISTING, NOOP -> existing.getId();
                            case ERROR -> throw new DuplicateIdempotencyKeyException(ex.getMessage());
                        })
                        .orElseThrow(() -> ex);
            }
            throw ex;
        }
    }

    @Override
    @Transactional
    public void cancel(long jobId) {
        TaskJobEntity e = repository.findById(jobId).orElseThrow(() -> new CommandSubsystemException("Job not found: " + jobId));
        e.setCancelledAt(Instant.now());
        e.setStatus(TaskJobStatus.CANCELLED);
        e.setUpdatedAt(Instant.now());
    }

    @Override
    @Transactional
    public void requeueFromDlq(long jobId) {
        TaskJobEntity e = repository.findById(jobId).orElseThrow(() -> new CommandSubsystemException("Job not found: " + jobId));
        if (e.getStatus() != TaskJobStatus.DEAD_LETTER) {
            throw new CommandSubsystemException("Job " + jobId + " is not in DEAD_LETTER status");
        }
        e.setStatus(TaskJobStatus.PENDING);
        e.setAttempt(0);
        e.setLastError(null);
        e.setNextRunAt(Instant.now());
        e.setUpdatedAt(Instant.now());
    }
}
