package com.yaman.reliable.subsystem.taskqueue.jpa;

import com.yaman.reliable.subsystem.taskqueue.TaskJobHandler;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public final class TaskHandlerRegistry {

    private final Map<String, TaskJobHandler> byType;

    public TaskHandlerRegistry(Collection<TaskJobHandler> handlers) {
        Map<String, TaskJobHandler> m = new HashMap<>();
        for (TaskJobHandler h : handlers) {
            if (m.put(h.type(), h) != null) {
                throw new IllegalStateException("Duplicate task handler for type: " + h.type());
            }
        }
        this.byType = Map.copyOf(m);
    }

    public TaskJobHandler getRequired(String type) {
        TaskJobHandler h = byType.get(type);
        if (h == null) {
            throw new IllegalStateException("No TaskJobHandler registered for type: " + type);
        }
        return h;
    }
}
