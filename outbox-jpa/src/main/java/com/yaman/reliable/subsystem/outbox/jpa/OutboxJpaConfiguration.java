package com.yaman.reliable.subsystem.outbox.jpa;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yaman.reliable.subsystem.core.payload.PayloadStorage;
import com.yaman.reliable.subsystem.outbox.OutboxClient;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
@EnableJpaRepositories(basePackageClasses = OutboxEventRepository.class)
@EntityScan(basePackageClasses = OutboxEventEntity.class)
public class OutboxJpaConfiguration {

    @Bean
    @ConditionalOnMissingBean(MeterRegistry.class)
    public MeterRegistry reliableSubsystemMeterRegistry() {
        return new SimpleMeterRegistry();
    }

    @Bean
    @ConditionalOnMissingBean(ObjectMapper.class)
    public ObjectMapper subsystemObjectMapper() {
        return new ObjectMapper();
    }

    @Bean
    @ConditionalOnMissingBean(TransactionTemplate.class)
    public TransactionTemplate subsystemTransactionTemplate(PlatformTransactionManager txManager) {
        return new TransactionTemplate(txManager);
    }

    @Bean
    @ConditionalOnMissingBean
    public OutboxClient outboxClient(
            OutboxEventRepository repository,
            PayloadStorage payloadStorage,
            OutboxSettings settings,
            ObjectMapper objectMapper,
            TransactionTemplate transactionTemplate,
            MeterRegistry meterRegistry) {
        return new DefaultOutboxClient(
                repository, payloadStorage, settings, objectMapper, transactionTemplate, meterRegistry);
    }
}
