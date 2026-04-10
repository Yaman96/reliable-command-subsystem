package com.yaman.reliable.subsystem.taskqueue;

import java.time.Instant;

/**
 * Read model for a persisted task job.
 */
public record TaskJobView(
        long id,
        String queueName,
        String tenantId,
        String type,
        TaskJobStatus status,
        int attempt,
        int schemaVersion,
        byte[] payload,
        Instant nextRunAt,
        Instant deadlineAt,
        String lastError
) {}
