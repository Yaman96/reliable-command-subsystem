package com.yaman.reliable.subsystem.core.retry;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

public final class BackoffPolicies {

    private BackoffPolicies() {}

    public static BackoffPolicy fixed(Duration delay) {
        return (attempt, now) -> delay;
    }

    public static BackoffPolicy exponential(Duration base, double multiplier, Duration max) {
        return (attempt, now) -> {
            double pow = Math.pow(multiplier, Math.max(0, attempt - 1));
            long nanos = (long) (base.toNanos() * pow);
            Duration d = Duration.ofNanos(Math.min(nanos, max.toNanos()));
            return d.isNegative() || d.isZero() ? base : d;
        };
    }

    public static BackoffPolicy exponentialWithJitter(
            Duration base, double multiplier, Duration max, double jitterRatio) {
        BackoffPolicy exp = exponential(base, multiplier, max);
        return (attempt, now) -> {
            Duration raw = exp.nextDelay(attempt, now);
            double j = 1.0 + (ThreadLocalRandom.current().nextDouble() * 2 - 1) * jitterRatio;
            long nanos = (long) (raw.toNanos() * j);
            return Duration.ofNanos(Math.max(0, Math.min(nanos, max.toNanos())));
        };
    }
}
