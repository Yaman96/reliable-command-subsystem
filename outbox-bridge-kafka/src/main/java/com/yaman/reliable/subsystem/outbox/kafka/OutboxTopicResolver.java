package com.yaman.reliable.subsystem.outbox.kafka;

import com.yaman.reliable.subsystem.outbox.OutboxEventView;

@FunctionalInterface
public interface OutboxTopicResolver {

    String resolve(OutboxEventView event);
}
