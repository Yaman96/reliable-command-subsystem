package com.yaman.reliable.subsystem.outbox.kafka;

import com.yaman.reliable.subsystem.outbox.OutboxEventView;
import com.yaman.reliable.subsystem.outbox.OutboxPublisher;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Publishes outbox payload to Kafka; adds correlation headers when present.
 */
@SuppressWarnings("rawtypes")
public class KafkaOutboxPublisher implements OutboxPublisher {

    private final KafkaTemplate kafkaTemplate;
    private final OutboxTopicResolver topicResolver;
    private final long sendTimeoutSeconds;

    public KafkaOutboxPublisher(
            KafkaTemplate kafkaTemplate,
            OutboxTopicResolver topicResolver,
            long sendTimeoutSeconds) {
        this.kafkaTemplate = kafkaTemplate;
        this.topicResolver = topicResolver;
        this.sendTimeoutSeconds = sendTimeoutSeconds;
    }

    @Override
    public void publish(OutboxEventView event) throws Exception {
        String topic = topicResolver.resolve(event);
        String key = event.partitionKey() != null ? event.partitionKey() : String.valueOf(event.id());
        ProducerRecord<String, byte[]> record = new ProducerRecord<>(topic, key, event.payload());
        if (event.traceId() != null) {
            record.headers().add("traceId", event.traceId().getBytes(StandardCharsets.UTF_8));
        }
        if (event.correlationId() != null) {
            record.headers().add("correlationId", event.correlationId().getBytes(StandardCharsets.UTF_8));
        }
        if (event.causationId() != null) {
            record.headers().add("causationId", event.causationId().getBytes(StandardCharsets.UTF_8));
        }
        event.headers().forEach((k, v) -> record.headers().add(k, v.getBytes(StandardCharsets.UTF_8)));
        kafkaTemplate.send(record).get(sendTimeoutSeconds, TimeUnit.SECONDS);
    }
}
