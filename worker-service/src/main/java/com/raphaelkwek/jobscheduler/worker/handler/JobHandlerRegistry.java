package com.raphaelkwek.jobscheduler.worker.handler;

import com.raphaelkwek.jobscheduler.common.handler.JobHandler;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class JobHandlerRegistry {

    private final Map<String, JobHandler> handlersByType;

    public JobHandlerRegistry(List<JobHandler> handlers) {
        this.handlersByType = handlers.stream()
                .collect(Collectors.toMap(JobHandler::jobType, handler -> handler, (a, b) -> {
                    throw new IllegalStateException("Duplicate handler for job type '" + a.jobType() + "': "
                            + a.getClass().getSimpleName() + " and " + b.getClass().getSimpleName());
                }));
    }

    public JobHandler find(String jobType) {
        JobHandler handler = handlersByType.get(jobType);
        if (handler == null) {
            throw new IllegalArgumentException("No handler registered for job type: " + jobType);
        }
        return handler;
    }
}
