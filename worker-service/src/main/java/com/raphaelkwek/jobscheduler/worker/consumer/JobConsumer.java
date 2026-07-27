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
        Job job = jobRepository.findById(event.getJobId())
                .orElseThrow(() -> new IllegalStateException("Job not found: " + event.getJobId()));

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
