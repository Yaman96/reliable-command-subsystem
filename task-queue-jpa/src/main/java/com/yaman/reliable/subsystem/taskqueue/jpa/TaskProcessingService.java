package com.yaman.reliable.subsystem.taskqueue.jpa;

import com.yaman.reliable.subsystem.core.payload.PayloadStorage;
import com.yaman.reliable.subsystem.core.retry.BackoffPolicy;
import com.yaman.reliable.subsystem.taskqueue.TaskJobStatus;
import com.yaman.reliable.subsystem.taskqueue.TaskJobView;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class TaskProcessingService {

    private final TaskJobRepository repository;
    private final PayloadStorage payloadStorage;
    private final TaskQueueSettings settings;
    private final BackoffPolicy backoffPolicy;
    private final Counter processedCounter;
    private final Counter failedCounter;
    private final Counter dlqCounter;

    public TaskProcessingService(
            TaskJobRepository repository,
            PayloadStorage payloadStorage,
            TaskQueueSettings settings,
            BackoffPolicy backoffPolicy,
            MeterRegistry meterRegistry) {
        this.repository = repository;
        this.payloadStorage = payloadStorage;
        this.settings = settings;
        this.backoffPolicy = backoffPolicy;
        this.processedCounter = meterRegistry.counter("subsystem.task.queue.processed");
        this.failedCounter = meterRegistry.counter("subsystem.task.queue.failed");
        this.dlqCounter = meterRegistry.counter("subsystem.task.queue.dlq");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public List<TaskJobView> claimBatch(int limit) {
        Instant now = Instant.now();
        List<TaskJobEntity> locked =
                repository.lockNextBatch(now, limit, settings.workerQueueFilter());
        List<TaskJobView> views = new ArrayList<>();
        for (TaskJobEntity e : locked) {
            e.setStatus(TaskJobStatus.PROCESSING);
            e.setUpdatedAt(now);
            TaskJobEntity saved = repository.save(e);
            views.add(TaskJobMapper.toView(saved, payloadStorage));
        }
        return views;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSuccess(long jobId) {
        TaskJobEntity e = repository.findById(jobId).orElseThrow();
        e.setStatus(TaskJobStatus.SUCCEEDED);
        e.setLastError(null);
        e.setUpdatedAt(Instant.now());
        processedCounter.increment();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailure(long jobId, Throwable error) {
        TaskJobEntity e = repository.findById(jobId).orElseThrow();
        int nextAttempt = e.getAttempt() + 1;
        e.setAttempt(nextAttempt);
        e.setLastError(stackTrace(error));
        e.setUpdatedAt(Instant.now());
        if (nextAttempt >= e.getMaxAttempts()) {
            e.setStatus(TaskJobStatus.DEAD_LETTER);
            dlqCounter.increment();
        } else {
            e.setStatus(TaskJobStatus.FAILED_RETRY);
            Instant now = Instant.now();
            var delay = backoffPolicy.nextDelay(nextAttempt, now);
            e.setNextRunAt(now.plus(delay));
            failedCounter.increment();
        }
    }

    private static String stackTrace(Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        String s = sw.toString();
        return s.length() > 8000 ? s.substring(0, 8000) : s;
    }
}
