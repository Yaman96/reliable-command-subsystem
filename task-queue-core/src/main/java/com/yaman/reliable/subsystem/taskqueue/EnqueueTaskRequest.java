package com.yaman.reliable.subsystem.taskqueue;

import com.yaman.reliable.subsystem.core.TracingIds;

import java.time.Instant;
import java.util.Optional;

/**
 * Request to enqueue a task job.
 */
public record EnqueueTaskRequest(
        String queueName,
        String tenantId,
        String type,
        String partitionKey,
        String idempotencyKey,
        int schemaVersion,
        byte[] payload,
        int priority,
        Instant deadlineAt,
        int maxAttempts,
        TracingIds tracingIds
) {

    public EnqueueTaskRequest {
        if (queueName == null || queueName.isBlank()) {
            throw new IllegalArgumentException("queueName required");
        }
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("type required");
        }
        if (payload == null) {
            throw new IllegalArgumentException("payload required");
        }
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1");
        }
        if (tracingIds == null) {
            tracingIds = TracingIds.empty();
        }
    }

    public Optional<String> tenantIdOpt() {
        return Optional.ofNullable(tenantId);
    }

    public Optional<String> partitionKeyOpt() {
        return Optional.ofNullable(partitionKey);
    }

    public Optional<String> idempotencyKeyOpt() {
        return Optional.ofNullable(idempotencyKey);
    }

    public Optional<Instant> deadlineAtOpt() {
        return Optional.ofNullable(deadlineAt);
    }
}
