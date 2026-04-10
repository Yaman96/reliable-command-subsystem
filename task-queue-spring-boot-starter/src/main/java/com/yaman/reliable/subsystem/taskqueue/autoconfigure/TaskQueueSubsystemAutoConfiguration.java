package com.yaman.reliable.subsystem.taskqueue.autoconfigure;

import com.yaman.reliable.subsystem.core.payload.InlinePayloadStorage;
import com.yaman.reliable.subsystem.core.payload.PayloadStorage;
import com.yaman.reliable.subsystem.core.retry.BackoffPolicies;
import com.yaman.reliable.subsystem.core.retry.BackoffPolicy;
import com.yaman.reliable.subsystem.taskqueue.jpa.TaskJobRepository;
import com.yaman.reliable.subsystem.taskqueue.jpa.TaskJobWorker;
import com.yaman.reliable.subsystem.taskqueue.jpa.TaskQueueJpaConfiguration;
import com.yaman.reliable.subsystem.taskqueue.jpa.TaskQueueSettings;
import org.springframework.boot.actuate.autoconfigure.health.ConditionalOnEnabledHealthIndicator;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

@AutoConfiguration
@ConditionalOnProperty(prefix = "app.commands.task-queue", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(TaskQueueSubsystemProperties.class)
@Import(TaskQueueJpaConfiguration.class)
@EnableScheduling
public class TaskQueueSubsystemAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(PayloadStorage.class)
    public PayloadStorage taskQueuePayloadStorage() {
        return new InlinePayloadStorage();
    }

    @Bean
    @ConditionalOnMissingBean(TaskQueueSettings.class)
    public TaskQueueSettings taskQueueSettings(TaskQueueSubsystemProperties properties) {
        return properties.toTaskQueueSettings();
    }

    @Bean(name = "taskQueueBackoffPolicy")
    @ConditionalOnMissingBean(name = "taskQueueBackoffPolicy")
    public BackoffPolicy taskQueueBackoffPolicy(TaskQueueSubsystemProperties properties) {
        var r = properties.getRetry();
        return switch (r.getMode()) {
            case "fixed" -> BackoffPolicies.fixed(r.getBaseDelay());
            case "exponential_jitter" -> BackoffPolicies.exponentialWithJitter(
                    r.getBaseDelay(), r.getMultiplier(), r.getMaxDelay(), r.getJitterRatio());
            default -> BackoffPolicies.exponential(r.getBaseDelay(), r.getMultiplier(), r.getMaxDelay());
        };
    }

    @Bean
    @ConditionalOnBean(TaskJobWorker.class)
    public TaskQueueWorkerScheduler taskQueueWorkerScheduler(
            TaskJobWorker worker, TaskQueueSubsystemProperties properties) {
        return new TaskQueueWorkerScheduler(worker, properties);
    }

    @Bean
    @ConditionalOnBean(TaskJobRepository.class)
    @ConditionalOnEnabledHealthIndicator("taskQueue")
    public HealthIndicator taskQueue(TaskJobRepository repository) {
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
