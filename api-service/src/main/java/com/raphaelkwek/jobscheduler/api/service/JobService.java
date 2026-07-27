package com.raphaelkwek.jobscheduler.api.service;

import com.raphaelkwek.jobscheduler.api.exception.JobNotFoundException;
import com.raphaelkwek.jobscheduler.api.repository.JobRepository;
import com.raphaelkwek.jobscheduler.common.kafka.JobTopics;
import com.raphaelkwek.jobscheduler.common.model.Job;
import com.raphaelkwek.jobscheduler.common.model.JobEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class JobService {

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
        kafkaTemplate.send(JobTopics.PENDING, id.toString(), new JobEvent(id, type, payload));
        return job;
    }

    public Job getJob(UUID id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
    }
}
