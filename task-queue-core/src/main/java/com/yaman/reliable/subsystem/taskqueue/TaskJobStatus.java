package com.yaman.reliable.subsystem.taskqueue;

public enum TaskJobStatus {
    PENDING,
    SCHEDULED,
    PROCESSING,
    SUCCEEDED,
    /** Failed but eligible for retry (waiting for next_run_at). */
    FAILED_RETRY,
    DEAD_LETTER,
    CANCELLED
}
