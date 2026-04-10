package com.yaman.reliable.subsystem.core.retry;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackoffPoliciesTest {

    private static final Instant NOW = Instant.parse("2025-01-01T00:00:00Z");

    @Test
    void fixed_returnsConstant() {
        BackoffPolicy p = BackoffPolicies.fixed(Duration.ofSeconds(5));
        assertEquals(Duration.ofSeconds(5), p.nextDelay(1, NOW));
        assertEquals(Duration.ofSeconds(5), p.nextDelay(3, NOW));
    }

    @Test
    void exponential_increases() {
        BackoffPolicy p = BackoffPolicies.exponential(Duration.ofSeconds(1), 2.0, Duration.ofMinutes(10));
        assertTrue(p.nextDelay(1, NOW).compareTo(Duration.ZERO) > 0);
        assertTrue(p.nextDelay(2, NOW).compareTo(p.nextDelay(1, NOW)) >= 0);
    }
}
