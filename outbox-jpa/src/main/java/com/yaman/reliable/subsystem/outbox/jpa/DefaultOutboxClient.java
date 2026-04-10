package com.yaman.reliable.subsystem.outbox.jpa;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaman.reliable.subsystem.core.CommandSubsystemException;
import com.yaman.reliable.subsystem.core.DuplicateIdempotencyKeyException;
import com.yaman.reliable.subsystem.core.IdempotencyDuplicateBehavior;
import com.yaman.reliable.subsystem.core.payload.PayloadStorage;
import com.yaman.reliable.subsystem.outbox.OutboxClient;
import com.yaman.reliable.subsystem.outbox.OutboxEventStatus;
import com.yaman.reliable.subsystem.outbox.PublishOutboxEventRequest;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

public class DefaultOutboxClient implements OutboxClient {

    private final OutboxEventRepository repository;
    private final PayloadStorage payloadStorage;
    private final OutboxSettings settings;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;
    private final Counter publishedCounter;
    private final Counter duplicateCounter;

    public DefaultOutboxClient(
            OutboxEventRepository repository,
            PayloadStorage payloadStorage,
            OutboxSettings settings,
            ObjectMapper objectMapper,
            TransactionTemplate transactionTemplate,
            MeterRegistry meterRegistry) {
        this.repository = repository;
        this.payloadStorage = payloadStorage;
        this.settings = settings;
        this.objectMapper = objectMapper;
        this.transactionTemplate = transactionTemplate;
        this.publishedCounter = meterRegistry.counter("subsystem.outbox.appended");
        this.duplicateCounter = meterRegistry.counter("subsystem.outbox.idempotency.duplicate");
    }

    @Override
    @Transactional
    public long publishEvent(PublishOutboxEventRequest request) {
        return publishEvent(request, IdempotencyDuplicateBehavior.ERROR);
    }

    @Override
    @Transactional
    public long publishEvent(PublishOutboxEventRequest request, IdempotencyDuplicateBehavior duplicateBehavior) {
        return persist(request, duplicateBehavior);
    }

    @Override
    public void publishAfterCommit(PublishOutboxEventRequest request) {
        publishAfterCommit(request, IdempotencyDuplicateBehavior.ERROR);
    }

    @Override
    public void publishAfterCommit(PublishOutboxEventRequest request, IdempotencyDuplicateBehavior duplicateBehavior) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            if (settings.missingTransactionBehavior() == OutboxSettings.MissingTransactionBehavior.FAIL) {
                throw new CommandSubsystemException("No active transaction for publishAfterCommit");
            }
            transactionTemplate.executeWithoutResult(s -> persist(request, duplicateBehavior));
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                transactionTemplate.executeWithoutResult(s -> persist(request, duplicateBehavior));
            }
        });
    }

    private long persist(PublishOutboxEventRequest request, IdempotencyDuplicateBehavior duplicateBehavior) {
        String tenantKey = request.tenantId() == null || request.tenantId().isBlank() ? "" : request.tenantId().trim();
        if (request.idempotencyKey() != null && !request.idempotencyKey().isBlank()) {
            Optional<OutboxEventEntity> existing =
                    repository.findByTenantKeyAndIdempotencyKey(tenantKey, request.idempotencyKey());
            if (existing.isPresent()) {
                duplicateCounter.increment();
                return switch (duplicateBehavior) {
                    case RETURN_EXISTING, NOOP -> existing.get().getId();
                    case ERROR -> throw new DuplicateIdempotencyKeyException(
                            "Duplicate outbox idempotency key tenant=" + tenantKey);
                };
            }
        }

        OutboxEventEntity e = new OutboxEventEntity();
        e.setTenantKey(tenantKey);
        e.setAggregateType(request.aggregateType());
        e.setAggregateId(request.aggregateId());
        e.setEventType(request.eventType());
        e.setPartitionKey(request.partitionKey());
        e.setIdempotencyKey(request.idempotencyKey());
        e.setStatus(OutboxEventStatus.PENDING);
        e.setSchemaVersion(request.schemaVersion());
        e.setDeadlineAt(request.deadlineAt());
        e.setMaxAttempts(request.maxPublishAttempts());
        e.setNextRunAt(Instant.now());
        e.setTraceId(request.tracingIds().traceId());
        e.setCorrelationId(request.tracingIds().correlationId());
        e.setCausationId(request.tracingIds().causationId());
        e.setCreatedAt(Instant.now());
        e.setUpdatedAt(Instant.now());

        try {
            e.setHeadersJson(objectMapper.writeValueAsString(request.headers() == null ? Map.of() : request.headers()));
        } catch (Exception ex) {
            throw new CommandSubsystemException("Failed to serialize headers", ex);
        }

        byte[] payload = request.payload();
        if (payload.length <= settings.effectiveMaxInlinePayloadBytes()) {
            e.setPayloadInline(payload);
        } else {
            e.setPayloadRef(payloadStorage.store(payload));
        }

        try {
            OutboxEventEntity saved = repository.save(e);
            publishedCounter.increment();
            return saved.getId();
        } catch (DataIntegrityViolationException ex) {
            if (request.idempotencyKey() != null && !request.idempotencyKey().isBlank()) {
                return repository
                        .findByTenantKeyAndIdempotencyKey(tenantKey, request.idempotencyKey())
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
    public void cancel(long eventId) {
        OutboxEventEntity e =
                repository.findById(eventId).orElseThrow(() -> new CommandSubsystemException("Outbox event not found: " + eventId));
        e.setCancelledAt(Instant.now());
        e.setStatus(OutboxEventStatus.CANCELLED);
        e.setUpdatedAt(Instant.now());
    }

    @Override
    @Transactional
    public void requeueFromDlq(long eventId) {
        OutboxEventEntity e =
                repository.findById(eventId).orElseThrow(() -> new CommandSubsystemException("Outbox event not found: " + eventId));
        if (e.getStatus() != OutboxEventStatus.DEAD_LETTER) {
            throw new CommandSubsystemException("Outbox event " + eventId + " is not DEAD_LETTER");
        }
        e.setStatus(OutboxEventStatus.PENDING);
        e.setAttempt(0);
        e.setLastError(null);
        e.setNextRunAt(Instant.now());
        e.setUpdatedAt(Instant.now());
    }
}
