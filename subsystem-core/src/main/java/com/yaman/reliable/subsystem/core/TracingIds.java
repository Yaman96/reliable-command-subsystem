package com.yaman.reliable.subsystem.core;

import java.util.Optional;

/**
 * Correlation metadata for cross-service tracing (HTTP, messaging).
 *
 * @param traceId       W3C trace id or platform trace id
 * @param correlationId business correlation (e.g. order id)
 * @param causationId   id of the message/command that caused this unit of work
 */
public record TracingIds(String traceId, String correlationId, String causationId) {

    public static TracingIds empty() {
        return new TracingIds(null, null, null);
    }

    public TracingIds withTraceId(String traceId) {
        return new TracingIds(traceId, correlationId, causationId);
    }

    public TracingIds withCorrelationId(String correlationId) {
        return new TracingIds(traceId, correlationId, causationId);
    }

    public TracingIds withCausationId(String causationId) {
        return new TracingIds(traceId, correlationId, causationId);
    }

    public Optional<String> traceIdOpt() {
        return Optional.ofNullable(traceId);
    }

    public Optional<String> correlationIdOpt() {
        return Optional.ofNullable(correlationId);
    }

    public Optional<String> causationIdOpt() {
        return Optional.ofNullable(causationId);
    }
}
