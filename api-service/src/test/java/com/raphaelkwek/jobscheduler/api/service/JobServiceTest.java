package com.raphaelkwek.jobscheduler.api.service;

import com.raphaelkwek.jobscheduler.api.exception.JobNotFoundException;
import com.raphaelkwek.jobscheduler.api.repository.JobRepository;
import com.raphaelkwek.jobscheduler.common.kafka.JobTopics;
import com.raphaelkwek.jobscheduler.common.model.Job;
import com.raphaelkwek.jobscheduler.common.model.JobEvent;
import com.raphaelkwek.jobscheduler.common.model.JobStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private KafkaTemplate<String, JobEvent> kafkaTemplate;

    @Test
    void submitJobSavesPendingJobAndPublishesEvent() {
        when(kafkaTemplate.send(anyString(), anyString(), any(JobEvent.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        JobService jobService = new JobService(jobRepository, kafkaTemplate);

        Job job = jobService.submitJob("image-resize", "{\"width\":100}");

        assertThat(job.getType()).isEqualTo("image-resize");
        verify(jobRepository).save(job);

        ArgumentCaptor<JobEvent> eventCaptor = ArgumentCaptor.forClass(JobEvent.class);
        verify(kafkaTemplate).send(eq(JobTopics.PENDING), eq(job.getId().toString()), eventCaptor.capture());
        assertThat(eventCaptor.getValue().getJobId()).isEqualTo(job.getId());
        assertThat(eventCaptor.getValue().getType()).isEqualTo("image-resize");
        assertThat(eventCaptor.getValue().getPayload()).isEqualTo("{\"width\":100}");
    }

    @Test
    void submitJobMarksJobFailedWhenPublishFails() {
        AtomicReference<Job> savedJob = new AtomicReference<>();
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> {
            Job argument = invocation.getArgument(0);
            savedJob.set(argument);
            return argument;
        });
        when(jobRepository.findById(any(UUID.class))).thenAnswer(invocation -> Optional.of(savedJob.get()));
        when(kafkaTemplate.send(anyString(), anyString(), any(JobEvent.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("broker unreachable")));

        JobService jobService = new JobService(jobRepository, kafkaTemplate);

        Job job = jobService.submitJob("image-resize", "{\"width\":100}");

        assertThat(job.getStatus()).isEqualTo(JobStatus.FAILED);
        verify(jobRepository, times(2)).save(job);
    }

    @Test
    void getJobThrowsWhenNotFound() {
        JobService jobService = new JobService(jobRepository, kafkaTemplate);
        UUID missingId = UUID.randomUUID();
        when(jobRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jobService.getJob(missingId))
                .isInstanceOf(JobNotFoundException.class);
    }
}
