package com.yaman.reliable.subsystem.taskqueue.jpa;

import com.yaman.reliable.subsystem.core.payload.PayloadStorage;
import com.yaman.reliable.subsystem.taskqueue.TaskJobView;

final class TaskJobMapper {

    private TaskJobMapper() {}

    static TaskJobView toView(TaskJobEntity e, PayloadStorage storage) {
        byte[] payload;
        if (e.getPayloadRef() != null && !e.getPayloadRef().isBlank()) {
            payload = storage.load(e.getPayloadRef());
        } else if (e.getPayloadInline() != null) {
            payload = e.getPayloadInline();
        } else {
            payload = new byte[0];
        }
        return new TaskJobView(
                e.getId(),
                e.getQueueName(),
                e.getTenantKey().isEmpty() ? null : e.getTenantKey(),
                e.getType(),
                e.getStatus(),
                e.getAttempt(),
                e.getSchemaVersion(),
                payload,
                e.getNextRunAt(),
                e.getDeadlineAt(),
                e.getLastError());
    }
}
