package com.yaman.reliable.subsystem.core;

/**
 * How to behave when the same idempotency key is registered again.
 */
public enum IdempotencyDuplicateBehavior {
    /** Return the existing record id without creating a duplicate. */
    RETURN_EXISTING,
    /** Silently ignore the second registration (no-op). */
    NOOP,
    /** Throw {@link DuplicateIdempotencyKeyException}. */
    ERROR
}
