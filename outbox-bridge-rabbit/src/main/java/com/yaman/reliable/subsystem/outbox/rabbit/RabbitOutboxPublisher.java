package com.yaman.reliable.subsystem.outbox.rabbit;

import com.yaman.reliable.subsystem.outbox.OutboxEventView;
import com.yaman.reliable.subsystem.outbox.OutboxPublisher;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageBuilderSupport;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

/**
 * Publishes outbox events to RabbitMQ with optional correlation headers.
 */
public class RabbitOutboxPublisher implements OutboxPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;

    public RabbitOutboxPublisher(RabbitTemplate rabbitTemplate, String exchange) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
    }

    @Override
    public void publish(OutboxEventView event) {
        String routingKey = event.eventType();
        MessageBuilderSupport<Message> builder = MessageBuilder.withBody(event.payload())
                .setContentType("application/json");
        if (event.traceId() != null) {
            builder.setHeader("traceId", event.traceId());
        }
        if (event.correlationId() != null) {
            builder.setHeader("correlationId", event.correlationId());
        }
        if (event.causationId() != null) {
            builder.setHeader("causationId", event.causationId());
        }
        event.headers().forEach(builder::setHeader);
        Message message = builder.build();
        rabbitTemplate.send(exchange, routingKey, message);
    }
}
