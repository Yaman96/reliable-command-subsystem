package com.yaman.reliable.subsystem.outbox;

import com.yaman.reliable.subsystem.core.TracingIds;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Request to append an outbox event (same DB transaction as business data).
 */
public record PublishOutboxEventRequest(
        String tenantId,
        String aggregateType,
        String aggregateId,
        String eventType,
        String partitionKey,
        String idempotencyKey,
        int schemaVersion,
        byte[] payload,
        Map<String, String> headers,
        Instant deadlineAt,
        int maxPublishAttempts,
        TracingIds tracingIds
) {

    public PublishOutboxEventRequest {
        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("eventType required");
        }
        if (payload == null) {
            throw new IllegalArgumentException("payload required");
        }
        if (maxPublishAttempts < 1) {
            throw new IllegalArgumentException("maxPublishAttempts must be >= 1");
        }
        if (headers == null) {
            headers = Map.of();
        }
        if (tracingIds == null) {
            tracingIds = TracingIds.empty();
        }
    }

    public Optional<String> tenantIdOpt() {
        return Optional.ofNullable(tenantId);
    }

    public Optional<String> aggregateTypeOpt() {
        return Optional.ofNullable(aggregateType);
    }

    public Optional<String> aggregateIdOpt() {
        return Optional.ofNullable(aggregateId);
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
