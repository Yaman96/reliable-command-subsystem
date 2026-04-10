package com.yaman.reliable.subsystem.outbox;

/**
 * Bridge to message broker (Kafka, RabbitMQ, etc.).
 */
public interface OutboxPublisher {

    void publish(OutboxEventView event) throws Exception;
}
