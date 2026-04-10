package com.yaman.reliable.subsystem.taskqueue.autoconfigure;

import com.yaman.reliable.subsystem.taskqueue.jpa.TaskJobWorker;
import org.springframework.scheduling.annotation.Scheduled;

public class TaskQueueWorkerScheduler {

    private final TaskJobWorker worker;
    private final TaskQueueSubsystemProperties properties;

    public TaskQueueWorkerScheduler(TaskJobWorker worker, TaskQueueSubsystemProperties properties) {
        this.worker = worker;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${app.commands.task-queue.poll-interval-ms:1000}")
    public void poll() {
        worker.runBatch(properties.getTaskQueue().getBatchSize());
    }
}
