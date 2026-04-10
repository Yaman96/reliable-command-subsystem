package com.yaman.reliable.subsystem.taskqueue.autoconfigure;

import com.yaman.reliable.subsystem.taskqueue.jpa.TaskQueueSettings;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
@ConfigurationProperties(prefix = "app.commands")
public class TaskQueueSubsystemProperties {

    private final TaskQueue taskQueue = new TaskQueue();
    private final Retry retry = new Retry();
    public TaskQueue getTaskQueue() {
        return taskQueue;
    }

    public Retry getRetry() {
        return retry;
    }

    public TaskQueueSettings toTaskQueueSettings() {
        TaskQueueSettings.MissingTransactionBehavior tx =
                switch (taskQueue.getMissingTransaction()) {
                    case FAIL -> TaskQueueSettings.MissingTransactionBehavior.FAIL;
                    case PERSIST_IMMEDIATELY -> TaskQueueSettings.MissingTransactionBehavior.PERSIST_IMMEDIATELY;
                };
        return new TaskQueueSettings(taskQueue.getMaxInlinePayloadBytes(), tx, taskQueue.getWorkerQueueFilter());
    }

    public static class TaskQueue {
        private boolean enabled = true;
        private int batchSize = 25;
        private long pollIntervalMs = 1000;
        private int maxInlinePayloadBytes = 65536;
        private String workerQueueFilter;
        private MissingTransaction missingTransaction = MissingTransaction.PERSIST_IMMEDIATELY;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getBatchSize() {
            return batchSize;
        }

        public void setBatchSize(int batchSize) {
            this.batchSize = batchSize;
        }

        public long getPollIntervalMs() {
            return pollIntervalMs;
        }

        public void setPollIntervalMs(long pollIntervalMs) {
            this.pollIntervalMs = pollIntervalMs;
        }

        public int getMaxInlinePayloadBytes() {
            return maxInlinePayloadBytes;
        }

        public void setMaxInlinePayloadBytes(int maxInlinePayloadBytes) {
            this.maxInlinePayloadBytes = maxInlinePayloadBytes;
        }

        public String getWorkerQueueFilter() {
            return workerQueueFilter;
        }

        public void setWorkerQueueFilter(String workerQueueFilter) {
            this.workerQueueFilter = workerQueueFilter;
        }

        public MissingTransaction getMissingTransaction() {
            return missingTransaction;
        }

        public void setMissingTransaction(MissingTransaction missingTransaction) {
            this.missingTransaction = missingTransaction;
        }
    }

    public enum MissingTransaction {
        PERSIST_IMMEDIATELY,
        FAIL
    }

    public static class Retry {
        private String mode = "exponential";
        private Duration baseDelay = Duration.ofSeconds(1);
        private double multiplier = 2.0;
        private Duration maxDelay = Duration.ofMinutes(5);
        private double jitterRatio = 0.2;

        public String getMode() {
            return mode;
        }

        public void setMode(String mode) {
            this.mode = mode;
        }

        public Duration getBaseDelay() {
            return baseDelay;
        }

        public void setBaseDelay(Duration baseDelay) {
            this.baseDelay = baseDelay;
        }

        public double getMultiplier() {
            return multiplier;
        }

        public void setMultiplier(double multiplier) {
            this.multiplier = multiplier;
        }

        public Duration getMaxDelay() {
            return maxDelay;
        }

        public void setMaxDelay(Duration maxDelay) {
            this.maxDelay = maxDelay;
        }

        public double getJitterRatio() {
            return jitterRatio;
        }

        public void setJitterRatio(double jitterRatio) {
            this.jitterRatio = jitterRatio;
        }
    }
}
