package com.yaman.reliable.subsystem.outbox.jpa;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaman.reliable.subsystem.core.payload.PayloadStorage;
import com.yaman.reliable.subsystem.outbox.OutboxEventView;

import java.util.Collections;
import java.util.Map;

final class OutboxEventMapper {

    private static final TypeReference<Map<String, String>> HEADER_TYPE = new TypeReference<>() {};

    private OutboxEventMapper() {}

    static OutboxEventView toView(OutboxEventEntity e, PayloadStorage storage, ObjectMapper objectMapper) {
        byte[] payload;
        if (e.getPayloadRef() != null && !e.getPayloadRef().isBlank()) {
            payload = storage.load(e.getPayloadRef());
        } else if (e.getPayloadInline() != null) {
            payload = e.getPayloadInline();
        } else {
            payload = new byte[0];
        }
        Map<String, String> headers = Collections.emptyMap();
        if (e.getHeadersJson() != null && !e.getHeadersJson().isBlank()) {
            try {
                headers = objectMapper.readValue(e.getHeadersJson(), HEADER_TYPE);
            } catch (Exception ignored) {
                headers = Collections.emptyMap();
            }
        }
        return new OutboxEventView(
                e.getId(),
                e.getTenantKey().isEmpty() ? null : e.getTenantKey(),
                e.getEventType(),
                e.getPartitionKey(),
                e.getTraceId(),
                e.getCorrelationId(),
                e.getCausationId(),
                e.getStatus(),
                e.getAttempt(),
                e.getSchemaVersion(),
                payload,
                headers,
                e.getNextRunAt(),
                e.getLastError());
    }
}
