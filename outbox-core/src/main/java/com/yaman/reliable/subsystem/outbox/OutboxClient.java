package com.yaman.reliable.subsystem.outbox;

import com.yaman.reliable.subsystem.core.IdempotencyDuplicateBehavior;

/**
 * Public API for transactional outbox.
 * <p>
 * Transaction semantics mirror {@link com.yaman.reliable.subsystem.taskqueue.TaskQueueClient}.
 */
public interface OutboxClient {

    long publishEvent(PublishOutboxEventRequest request);

    long publishEvent(PublishOutboxEventRequest request, IdempotencyDuplicateBehavior duplicateBehavior);

    void publishAfterCommit(PublishOutboxEventRequest request);

    void publishAfterCommit(PublishOutboxEventRequest request, IdempotencyDuplicateBehavior duplicateBehavior);

    void cancel(long eventId);

    void requeueFromDlq(long eventId);
}
