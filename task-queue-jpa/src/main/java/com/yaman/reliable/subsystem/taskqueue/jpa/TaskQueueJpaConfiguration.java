package com.yaman.reliable.subsystem.taskqueue.jpa;

import com.yaman.reliable.subsystem.core.payload.PayloadStorage;
import com.yaman.reliable.subsystem.core.retry.BackoffPolicy;
import com.yaman.reliable.subsystem.taskqueue.TaskJobHandler;
import com.yaman.reliable.subsystem.taskqueue.TaskQueueClient;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

/**
 * Registers JPA beans for the task queue. Imported by {@code task-queue-spring-boot-starter}.
 */
@Configuration
@EnableJpaRepositories(basePackageClasses = TaskJobRepository.class)
@EntityScan(basePackageClasses = TaskJobEntity.class)
public class TaskQueueJpaConfiguration {

    @Bean
    @ConditionalOnMissingBean(MeterRegistry.class)
    public MeterRegistry reliableSubsystemMeterRegistry() {
        return new SimpleMeterRegistry();
    }

    @Bean
    @ConditionalOnMissingBean
    public TaskHandlerRegistry taskHandlerRegistry(List<TaskJobHandler> handlers) {
        return new TaskHandlerRegistry(handlers);
    }

    @Bean
    @ConditionalOnMissingBean
    public TransactionTemplate subsystemTransactionTemplate(PlatformTransactionManager txManager) {
        return new TransactionTemplate(txManager);
    }

    @Bean
    @ConditionalOnBean({TaskJobRepository.class, PayloadStorage.class, TaskQueueSettings.class})
    @ConditionalOnMissingBean
    public TaskQueueClient taskQueueClient(
            TaskJobRepository repository,
            PayloadStorage payloadStorage,
            TaskQueueSettings settings,
            TransactionTemplate transactionTemplate,
            MeterRegistry meterRegistry) {
        return new DefaultTaskQueueClient(repository, payloadStorage, settings, transactionTemplate, meterRegistry);
    }

    @Bean
    @ConditionalOnBean(name = "taskQueueBackoffPolicy")
    @ConditionalOnMissingBean
    public TaskProcessingService taskProcessingService(
            TaskJobRepository repository,
            PayloadStorage payloadStorage,
            TaskQueueSettings settings,
            @Qualifier("taskQueueBackoffPolicy") BackoffPolicy backoffPolicy,
            MeterRegistry meterRegistry) {
        return new TaskProcessingService(repository, payloadStorage, settings, backoffPolicy, meterRegistry);
    }

    @Bean
    @ConditionalOnBean({TaskProcessingService.class, TaskHandlerRegistry.class})
    @ConditionalOnMissingBean
    public TaskJobWorker taskJobWorker(TaskProcessingService processing, TaskHandlerRegistry registry) {
        return new TaskJobWorker(processing, registry);
    }
}
