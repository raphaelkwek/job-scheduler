package com.raphaelkwek.jobscheduler.api.dto;

import com.raphaelkwek.jobscheduler.common.model.Job;
import com.raphaelkwek.jobscheduler.common.model.JobStatus;

import java.time.Instant;
import java.util.UUID;

public record JobResponse(
        UUID id,
        String type,
        JobStatus status,
        String result,
        Instant createdAt,
        Instant updatedAt) {

    public static JobResponse from(Job job) {
        return new JobResponse(
                job.getId(),
                job.getType(),
                job.getStatus(),
                job.getResult(),
                job.getCreatedAt(),
                job.getUpdatedAt());
    }
}
