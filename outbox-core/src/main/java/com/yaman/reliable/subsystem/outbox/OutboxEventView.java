package com.yaman.reliable.subsystem.outbox;

import java.time.Instant;
import java.util.Map;

public record OutboxEventView(
        long id,
        String tenantId,
        String eventType,
        String partitionKey,
        String traceId,
        String correlationId,
        String causationId,
        OutboxEventStatus status,
        int attempt,
        int schemaVersion,
        byte[] payload,
        Map<String, String> headers,
        Instant nextRunAt,
        String lastError
) {}
