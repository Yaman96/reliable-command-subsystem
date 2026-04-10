package com.yaman.reliable.subsystem.outbox.autoconfigure;

import com.yaman.reliable.subsystem.outbox.OutboxEventView;
import com.yaman.reliable.subsystem.outbox.OutboxPublisher;

import java.util.ArrayList;
import java.util.List;

/**
 * Fan-out to multiple brokers (Kafka + Rabbit) in one relay tick.
 */
public class CompositeOutboxPublisher implements OutboxPublisher {

    private final List<OutboxPublisher> delegates;

    public CompositeOutboxPublisher(List<OutboxPublisher> delegates) {
        this.delegates = List.copyOf(delegates);
    }

    @Override
    public void publish(OutboxEventView event) throws Exception {
        List<Exception> errors = new ArrayList<>();
        for (OutboxPublisher p : delegates) {
            try {
                p.publish(event);
            } catch (Exception e) {
                errors.add(e);
            }
        }
        if (!errors.isEmpty()) {
            Exception first = errors.get(0);
            for (int i = 1; i < errors.size(); i++) {
                first.addSuppressed(errors.get(i));
            }
            throw first;
        }
    }
}
