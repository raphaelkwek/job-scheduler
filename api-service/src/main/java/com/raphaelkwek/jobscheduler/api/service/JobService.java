package com.raphaelkwek.jobscheduler.api.service;

import com.raphaelkwek.jobscheduler.api.exception.JobNotFoundException;
import com.raphaelkwek.jobscheduler.api.repository.JobRepository;
import com.raphaelkwek.jobscheduler.common.kafka.JobTopics;
import com.raphaelkwek.jobscheduler.common.model.Job;
import com.raphaelkwek.jobscheduler.common.model.JobEvent;
import com.raphaelkwek.jobscheduler.common.model.JobStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class JobService {

    private static final Logger log = LoggerFactory.getLogger(JobService.class);

    private final JobRepository jobRepository;
    private final KafkaTemplate<String, JobEvent> kafkaTemplate;

    public JobService(JobRepository jobRepository, KafkaTemplate<String, JobEvent> kafkaTemplate) {
        this.jobRepository = jobRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    public Job submitJob(String type, String payload) {
        UUID id = UUID.randomUUID();
        Job job = new Job(id, type, payload);
        jobRepository.save(job);
        kafkaTemplate.send(JobTopics.PENDING, id.toString(), new JobEvent(id, type, payload))
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish JobEvent for job {}", id, ex);
                        try {
                            jobRepository.findById(id).ifPresent(failedJob -> {
                                failedJob.transitionTo(JobStatus.FAILED);
                                jobRepository.save(failedJob);
                            });
                        } catch (Exception saveEx) {
                            log.error("Failed to persist FAILED status for job {} after publish failure", id, saveEx);
                        }
                    }
                });
        return job;
    }

    public Job getJob(UUID id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
    }
}
