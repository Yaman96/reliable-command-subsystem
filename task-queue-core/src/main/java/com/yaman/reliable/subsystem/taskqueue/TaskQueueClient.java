package com.yaman.reliable.subsystem.taskqueue;

import com.yaman.reliable.subsystem.core.IdempotencyDuplicateBehavior;

/**
 * Public API for the task queue subsystem.
 * <p>
 * Transaction semantics:
 * <ul>
 *   <li>{@link #enqueue(EnqueueTaskRequest)} — persists in the current transaction (join if present).</li>
 *   <li>{@link #enqueueAfterCommit(EnqueueTaskRequest)} — persists only after successful commit.</li>
 * </ul>
 */
public interface TaskQueueClient {

    long enqueue(EnqueueTaskRequest request);

    long enqueue(EnqueueTaskRequest request, IdempotencyDuplicateBehavior duplicateBehavior);

    void enqueueAfterCommit(EnqueueTaskRequest request);

    void enqueueAfterCommit(EnqueueTaskRequest request, IdempotencyDuplicateBehavior duplicateBehavior);

    void cancel(long jobId);

    /**
     * Move a dead-letter job back to retry queue.
     */
    void requeueFromDlq(long jobId);
}
