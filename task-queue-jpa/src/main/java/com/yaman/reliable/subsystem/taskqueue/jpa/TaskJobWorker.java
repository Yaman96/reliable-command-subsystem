package com.yaman.reliable.subsystem.taskqueue.jpa;

import com.yaman.reliable.subsystem.taskqueue.TaskJobView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Pulls jobs using {@link TaskProcessingService} and dispatches to {@link TaskHandlerRegistry}.
 */
public class TaskJobWorker {

    private static final Logger log = LoggerFactory.getLogger(TaskJobWorker.class);

    private final TaskProcessingService processing;
    private final TaskHandlerRegistry registry;

    public TaskJobWorker(TaskProcessingService processing, TaskHandlerRegistry registry) {
        this.processing = processing;
        this.registry = registry;
    }

    public void runBatch(int batchSize) {
        List<TaskJobView> batch = processing.claimBatch(batchSize);
        for (TaskJobView job : batch) {
            try {
                registry.getRequired(job.type()).handle(job);
                processing.markSuccess(job.id());
            } catch (Exception ex) {
                log.warn("Task job {} type={} failed: {}", job.id(), job.type(), ex.toString());
                processing.markFailure(job.id(), ex);
            }
        }
    }
}
