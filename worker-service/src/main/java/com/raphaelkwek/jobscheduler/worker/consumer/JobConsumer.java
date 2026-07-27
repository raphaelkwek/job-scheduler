package com.raphaelkwek.jobscheduler.worker.consumer;

import com.raphaelkwek.jobscheduler.common.handler.JobHandler;
import com.raphaelkwek.jobscheduler.common.kafka.JobTopics;
import com.raphaelkwek.jobscheduler.common.model.Job;
import com.raphaelkwek.jobscheduler.common.model.JobEvent;
import com.raphaelkwek.jobscheduler.common.model.JobStatus;
import com.raphaelkwek.jobscheduler.worker.handler.JobHandlerRegistry;
import com.raphaelkwek.jobscheduler.worker.repository.JobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class JobConsumer {

    private static final Logger log = LoggerFactory.getLogger(JobConsumer.class);

    private final JobRepository jobRepository;
    private final JobHandlerRegistry handlerRegistry;

    public JobConsumer(JobRepository jobRepository, JobHandlerRegistry handlerRegistry) {
        this.jobRepository = jobRepository;
        this.handlerRegistry = handlerRegistry;
    }

    @KafkaListener(topics = JobTopics.PENDING, groupId = "job-workers")
    public void onJobSubmitted(JobEvent event) {
        Optional<Job> maybeJob = jobRepository.findById(event.getJobId());
        if (maybeJob.isEmpty()) {
            // No Job row to update, so there's nothing to mark FAILED - just log once clearly
            // instead of letting an exception escape and trigger 9 pointless Kafka redeliveries.
            log.error("Received job event for unknown job id {}", event.getJobId());
            return;
        }
        Job job = maybeJob.get();

        // Known gap (deliberately deferred): if the worker crashes between this RUNNING save and
        // the later SUCCEEDED/FAILED save, Kafka redelivers the same event, but transitionTo(RUNNING)
        // on an already-RUNNING job throws (RUNNING->RUNNING isn't a valid transition) instead of
        // resuming cleanly. Crash-recovery/idempotency is out of scope for this plan.
        job.transitionTo(JobStatus.RUNNING);
        jobRepository.save(job);

        try {
            JobHandler handler = handlerRegistry.find(event.getType());
            String result = handler.execute(event.getPayload());
            job.setResult(result);
            job.transitionTo(JobStatus.SUCCEEDED);
            jobRepository.save(job);
            log.info("Job {} succeeded", job.getId());
        } catch (Exception e) {
            log.error("Job {} failed", job.getId(), e);
            job.transitionTo(JobStatus.FAILED);
            jobRepository.save(job);
        }
    }
}
