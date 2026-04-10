package com.yaman.reliable.subsystem.outbox.jpa;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaman.reliable.subsystem.core.payload.PayloadStorage;
import com.yaman.reliable.subsystem.core.retry.BackoffPolicy;
import com.yaman.reliable.subsystem.outbox.OutboxEventStatus;
import com.yaman.reliable.subsystem.outbox.OutboxEventView;
import com.yaman.reliable.subsystem.outbox.OutboxPublisher;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class OutboxProcessingService {

    private final OutboxEventRepository repository;
    private final PayloadStorage payloadStorage;
    private final ObjectMapper objectMapper;
    private final BackoffPolicy backoffPolicy;
    private final OutboxPublisher publisher;
    private final Counter relayedCounter;
    private final Counter relayFailedCounter;
    private final Counter dlqCounter;

    public OutboxProcessingService(
            OutboxEventRepository repository,
            PayloadStorage payloadStorage,
            ObjectMapper objectMapper,
            BackoffPolicy backoffPolicy,
            OutboxPublisher publisher,
            MeterRegistry meterRegistry) {
        this.repository = repository;
        this.payloadStorage = payloadStorage;
        this.objectMapper = objectMapper;
        this.backoffPolicy = backoffPolicy;
        this.publisher = publisher;
        this.relayedCounter = meterRegistry.counter("subsystem.outbox.relayed");
        this.relayFailedCounter = meterRegistry.counter("subsystem.outbox.relay.failed");
        this.dlqCounter = meterRegistry.counter("subsystem.outbox.dlq");
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public List<OutboxEventView> claimBatch(int limit) {
        Instant now = Instant.now();
        List<OutboxEventEntity> locked = repository.lockNextBatch(now, limit);
        List<OutboxEventView> views = new ArrayList<>();
        for (OutboxEventEntity e : locked) {
            e.setStatus(OutboxEventStatus.PUBLISHING);
            e.setUpdatedAt(now);
            OutboxEventEntity saved = repository.save(e);
            views.add(OutboxEventMapper.toView(saved, payloadStorage, objectMapper));
        }
        return views;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markPublished(long eventId) {
        OutboxEventEntity e = repository.findById(eventId).orElseThrow();
        e.setStatus(OutboxEventStatus.PUBLISHED);
        e.setLastError(null);
        e.setUpdatedAt(Instant.now());
        relayedCounter.increment();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailure(long eventId, Throwable error) {
        OutboxEventEntity e = repository.findById(eventId).orElseThrow();
        int nextAttempt = e.getAttempt() + 1;
        e.setAttempt(nextAttempt);
        e.setLastError(stackTrace(error));
        e.setUpdatedAt(Instant.now());
        if (nextAttempt >= e.getMaxAttempts()) {
            e.setStatus(OutboxEventStatus.DEAD_LETTER);
            dlqCounter.increment();
        } else {
            e.setStatus(OutboxEventStatus.FAILED_RETRY);
            Instant now = Instant.now();
            e.setNextRunAt(now.plus(backoffPolicy.nextDelay(nextAttempt, now)));
            relayFailedCounter.increment();
        }
    }

    public void relayBatch(int limit) {
        List<OutboxEventView> batch = claimBatch(limit);
        for (OutboxEventView event : batch) {
            try {
                publisher.publish(event);
                markPublished(event.id());
            } catch (Exception ex) {
                markFailure(event.id(), ex);
            }
        }
    }

    private static String stackTrace(Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        String s = sw.toString();
        return s.length() > 8000 ? s.substring(0, 8000) : s;
    }
}
