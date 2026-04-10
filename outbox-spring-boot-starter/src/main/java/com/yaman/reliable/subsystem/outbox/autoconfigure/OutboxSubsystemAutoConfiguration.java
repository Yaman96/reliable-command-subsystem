package com.yaman.reliable.subsystem.outbox.autoconfigure;

import com.yaman.reliable.subsystem.core.payload.InlinePayloadStorage;
import com.yaman.reliable.subsystem.core.payload.PayloadStorage;
import com.yaman.reliable.subsystem.core.retry.BackoffPolicies;
import com.yaman.reliable.subsystem.core.retry.BackoffPolicy;
import com.yaman.reliable.subsystem.outbox.OutboxPublisher;
import com.yaman.reliable.subsystem.outbox.jpa.OutboxEventRepository;
import com.yaman.reliable.subsystem.outbox.jpa.OutboxJpaConfiguration;
import com.yaman.reliable.subsystem.outbox.jpa.OutboxProcessingService;
import com.yaman.reliable.subsystem.outbox.jpa.OutboxSettings;
import com.yaman.reliable.subsystem.outbox.kafka.KafkaOutboxPublisher;
import com.yaman.reliable.subsystem.outbox.kafka.OutboxTopicResolver;
import com.yaman.reliable.subsystem.outbox.rabbit.RabbitOutboxPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.actuate.autoconfigure.health.ConditionalOnEnabledHealthIndicator;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.ArrayList;
import java.util.List;

@AutoConfiguration
@ConditionalOnProperty(prefix = "app.commands.outbox", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(OutboxSubsystemProperties.class)
@Import(OutboxJpaConfiguration.class)
@EnableScheduling
public class OutboxSubsystemAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(PayloadStorage.class)
    public PayloadStorage payloadStorage() {
        return new InlinePayloadStorage();
    }

    @Bean
    @ConditionalOnMissingBean(OutboxSettings.class)
    public OutboxSettings outboxSettings(OutboxSubsystemProperties properties) {
        OutboxSettings.MissingTransactionBehavior tx =
                switch (properties.getOutbox().getMissingTransaction()) {
                    case FAIL -> OutboxSettings.MissingTransactionBehavior.FAIL;
                    case PERSIST_IMMEDIATELY -> OutboxSettings.MissingTransactionBehavior.PERSIST_IMMEDIATELY;
                };
        return new OutboxSettings(properties.getOutbox().getMaxInlinePayloadBytes(), tx);
    }

    @Bean(name = "outboxBackoffPolicy")
    @ConditionalOnMissingBean(name = "outboxBackoffPolicy")
    public BackoffPolicy outboxBackoffPolicy(OutboxSubsystemProperties properties) {
        var r = properties.getOutbox().getRetry();
        return switch (r.getMode()) {
            case "fixed" -> BackoffPolicies.fixed(r.getBaseDelay());
            case "exponential_jitter" -> BackoffPolicies.exponentialWithJitter(
                    r.getBaseDelay(), r.getMultiplier(), r.getMaxDelay(), r.getJitterRatio());
            default -> BackoffPolicies.exponential(r.getBaseDelay(), r.getMultiplier(), r.getMaxDelay());
        };
    }

    @Bean
    @ConditionalOnMissingBean(OutboxTopicResolver.class)
    public OutboxTopicResolver defaultOutboxTopicResolver() {
        return event -> event.eventType();
    }

    @Bean
    @ConditionalOnMissingBean(OutboxPublisher.class)
    public OutboxPublisher compositeOutboxPublisher(
            OutboxSubsystemProperties properties,
            ObjectProvider<KafkaTemplate<?, ?>> kafkaTemplate,
            ObjectProvider<RabbitTemplate> rabbitTemplate,
            OutboxTopicResolver topicResolver) {
        List<OutboxPublisher> delegates = new ArrayList<>();
        if (properties.getOutbox().getKafka().isEnabled()) {
            KafkaTemplate<?, ?> kt = kafkaTemplate.getIfAvailable();
            if (kt != null) {
                @SuppressWarnings("rawtypes")
                KafkaTemplate raw = (KafkaTemplate) kt;
                delegates.add(new KafkaOutboxPublisher(raw, topicResolver,
                        properties.getOutbox().getKafka().getSendTimeoutSeconds()));
            }
        }
        if (properties.getOutbox().getRabbit().isEnabled()) {
            RabbitTemplate rt = rabbitTemplate.getIfAvailable();
            if (rt != null) {
                delegates.add(new RabbitOutboxPublisher(rt, properties.getOutbox().getRabbit().getExchange()));
            }
        }
        if (delegates.isEmpty()) {
            throw new IllegalStateException(
                    "Outbox enabled but no bridge: enable Kafka or Rabbit and provide KafkaTemplate / RabbitTemplate");
        }
        return new CompositeOutboxPublisher(delegates);
    }

    @Bean
    @DependsOn("compositeOutboxPublisher")
    @ConditionalOnBean(OutboxPublisher.class)
    @ConditionalOnMissingBean
    public OutboxProcessingService outboxProcessingService(
            OutboxEventRepository repository,
            PayloadStorage payloadStorage,
            ObjectMapper objectMapper,
            @Qualifier("outboxBackoffPolicy") BackoffPolicy backoffPolicy,
            OutboxPublisher publisher,
            MeterRegistry meterRegistry) {
        return new OutboxProcessingService(
                repository, payloadStorage, objectMapper, backoffPolicy, publisher, meterRegistry);
    }

    @Bean
    @ConditionalOnBean(OutboxProcessingService.class)
    public OutboxRelayScheduler outboxRelayScheduler(
            OutboxProcessingService processingService, OutboxSubsystemProperties properties) {
        return new OutboxRelayScheduler(processingService, properties);
    }

    @Bean
    @ConditionalOnBean(OutboxEventRepository.class)
    @ConditionalOnEnabledHealthIndicator("outbox")
    public HealthIndicator outbox(OutboxEventRepository repository) {
        return () -> {
            long pending = repository.countPending();
            var oldest = repository.oldestPendingNextRun();
            return Health.up()
                    .withDetail("pending", pending)
                    .withDetail("oldestPendingNextRun", oldest != null ? oldest.toString() : "none")
                    .build();
        };
    }
}
