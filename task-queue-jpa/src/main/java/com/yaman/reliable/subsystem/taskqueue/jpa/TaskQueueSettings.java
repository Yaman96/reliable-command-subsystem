package com.yaman.reliable.subsystem.taskqueue.jpa;

/**
 * Runtime settings for task queue (constructed from Spring properties in starter).
 */
public record TaskQueueSettings(
        int maxInlinePayloadBytes,
        MissingTransactionBehavior missingTransactionBehavior,
        String workerQueueFilter
) {
    public enum MissingTransactionBehavior {
        /** Persist immediately without surrounding transaction. */
        PERSIST_IMMEDIATELY,
        /** Throw if no transaction is active. */
        FAIL
    }

    public TaskQueueSettings {
        missingTransactionBehavior = missingTransactionBehavior == null
                ? MissingTransactionBehavior.PERSIST_IMMEDIATELY
                : missingTransactionBehavior;
    }

    public int effectiveMaxInlinePayloadBytes() {
        return maxInlinePayloadBytes < 256 ? 65536 : maxInlinePayloadBytes;
    }
}
