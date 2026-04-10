package com.yaman.reliable.subsystem.taskqueue;

/**
 * Handles one job type. Register as a Spring bean or pass to dispatcher manually.
 */
public interface TaskJobHandler {

    String type();

    /**
     * Process the job. Throw to signal failure (retry / DLQ per policy).
     */
    void handle(TaskJobView job) throws Exception;
}
