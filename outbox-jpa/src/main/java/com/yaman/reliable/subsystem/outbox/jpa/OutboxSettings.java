package com.yaman.reliable.subsystem.outbox.jpa;

public record OutboxSettings(
        int maxInlinePayloadBytes,
        MissingTransactionBehavior missingTransactionBehavior
) {

    public enum MissingTransactionBehavior {
        PERSIST_IMMEDIATELY,
        FAIL
    }

    public OutboxSettings {
        missingTransactionBehavior = missingTransactionBehavior == null
                ? MissingTransactionBehavior.PERSIST_IMMEDIATELY
                : missingTransactionBehavior;
    }

    public int effectiveMaxInlinePayloadBytes() {
        return maxInlinePayloadBytes < 256 ? 65536 : maxInlinePayloadBytes;
    }
}
