package com.yaman.reliable.subsystem.core.retry;

import java.time.Duration;
import java.time.Instant;

/**
 * Computes delay before the next attempt after a failure.
 */
@FunctionalInterface
public interface BackoffPolicy {

    Duration nextDelay(int attemptAfterFailure, Instant now);
}
