package com.yaman.reliable.subsystem.outbox.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.commands")
public class OutboxSubsystemProperties {

    private final Outbox outbox = new Outbox();

    public Outbox getOutbox() {
        return outbox;
    }

    public static class Outbox {
        private boolean enabled = true;
        private int relayBatchSize = 25;
        private long relayPollIntervalMs = 1000;
        private int maxInlinePayloadBytes = 65536;
        private MissingTransaction missingTransaction = MissingTransaction.PERSIST_IMMEDIATELY;
        private final Kafka kafka = new Kafka();
        private final Rabbit rabbit = new Rabbit();
        private final Retry retry = new Retry();

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getRelayBatchSize() {
            return relayBatchSize;
        }

        public void setRelayBatchSize(int relayBatchSize) {
            this.relayBatchSize = relayBatchSize;
        }

        public long getRelayPollIntervalMs() {
            return relayPollIntervalMs;
        }

        public void setRelayPollIntervalMs(long relayPollIntervalMs) {
            this.relayPollIntervalMs = relayPollIntervalMs;
        }

        public int getMaxInlinePayloadBytes() {
            return maxInlinePayloadBytes;
        }

        public void setMaxInlinePayloadBytes(int maxInlinePayloadBytes) {
            this.maxInlinePayloadBytes = maxInlinePayloadBytes;
        }

        public MissingTransaction getMissingTransaction() {
            return missingTransaction;
        }

        public void setMissingTransaction(MissingTransaction missingTransaction) {
            this.missingTransaction = missingTransaction;
        }

        public Kafka getKafka() {
            return kafka;
        }

        public Rabbit getRabbit() {
            return rabbit;
        }

        public Retry getRetry() {
            return retry;
        }
    }

    public enum MissingTransaction {
        PERSIST_IMMEDIATELY,
        FAIL
    }

    public static class Kafka {
        private boolean enabled = true;
        private long sendTimeoutSeconds = 30;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public long getSendTimeoutSeconds() {
            return sendTimeoutSeconds;
        }

        public void setSendTimeoutSeconds(long sendTimeoutSeconds) {
            this.sendTimeoutSeconds = sendTimeoutSeconds;
        }
    }

    public static class Rabbit {
        private boolean enabled = true;
        private String exchange = "subsystem.outbox";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getExchange() {
            return exchange;
        }

        public void setExchange(String exchange) {
            this.exchange = exchange;
        }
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
