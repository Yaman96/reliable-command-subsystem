package com.yaman.reliable.subsystem.outbox;

public enum OutboxEventStatus {
    PENDING,
    PUBLISHING,
    PUBLISHED,
    FAILED_RETRY,
    DEAD_LETTER,
    CANCELLED
}
