package com.yaman.reliable.subsystem.outbox.autoconfigure;

import com.yaman.reliable.subsystem.outbox.jpa.OutboxProcessingService;
import org.springframework.scheduling.annotation.Scheduled;

public class OutboxRelayScheduler {

    private final OutboxProcessingService processingService;
    private final OutboxSubsystemProperties properties;

    public OutboxRelayScheduler(OutboxProcessingService processingService, OutboxSubsystemProperties properties) {
        this.processingService = processingService;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${app.commands.outbox.relay-poll-interval-ms:1000}")
    public void relayTick() {
        processingService.relayBatch(properties.getOutbox().getRelayBatchSize());
    }
}
