package com.raphaelkwek.jobscheduler.common.model;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JobTest {

    @Test
    void newJobStartsAsPending() {
        Job job = new Job(UUID.randomUUID(), "image-resize", "{}");

        assertThat(job.getStatus()).isEqualTo(JobStatus.PENDING);
    }

    @Test
    void pendingCanTransitionToRunning() {
        Job job = new Job(UUID.randomUUID(), "image-resize", "{}");

        job.transitionTo(JobStatus.RUNNING);

        assertThat(job.getStatus()).isEqualTo(JobStatus.RUNNING);
    }

    @Test
    void runningCanTransitionToSucceeded() {
        Job job = new Job(UUID.randomUUID(), "image-resize", "{}");
        job.transitionTo(JobStatus.RUNNING);

        job.transitionTo(JobStatus.SUCCEEDED);

        assertThat(job.getStatus()).isEqualTo(JobStatus.SUCCEEDED);
    }

    @Test
    void succeededCannotTransitionToRunning() {
        Job job = new Job(UUID.randomUUID(), "image-resize", "{}");
        job.transitionTo(JobStatus.RUNNING);
        job.transitionTo(JobStatus.SUCCEEDED);

        assertThatThrownBy(() -> job.transitionTo(JobStatus.RUNNING))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void pendingCannotTransitionDirectlyToSucceeded() {
        Job job = new Job(UUID.randomUUID(), "image-resize", "{}");

        assertThatThrownBy(() -> job.transitionTo(JobStatus.SUCCEEDED))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void pendingCanTransitionToFailed() {
        Job job = new Job(UUID.randomUUID(), "image-resize", "{}");

        job.transitionTo(JobStatus.FAILED);

        assertThat(job.getStatus()).isEqualTo(JobStatus.FAILED);
    }

    @Test
    void runningCanTransitionToFailed() {
        Job job = new Job(UUID.randomUUID(), "image-resize", "{}");
        job.transitionTo(JobStatus.RUNNING);

        job.transitionTo(JobStatus.FAILED);

        assertThat(job.getStatus()).isEqualTo(JobStatus.FAILED);
    }

    @Test
    void failedCanTransitionToRunning() {
        Job job = new Job(UUID.randomUUID(), "image-resize", "{}");
        job.transitionTo(JobStatus.RUNNING);
        job.transitionTo(JobStatus.FAILED);

        job.transitionTo(JobStatus.RUNNING);

        assertThat(job.getStatus()).isEqualTo(JobStatus.RUNNING);
    }

    @Test
    void failedCanTransitionToDeadLetter() {
        Job job = new Job(UUID.randomUUID(), "image-resize", "{}");
        job.transitionTo(JobStatus.RUNNING);
        job.transitionTo(JobStatus.FAILED);

        job.transitionTo(JobStatus.DEAD_LETTER);

        assertThat(job.getStatus()).isEqualTo(JobStatus.DEAD_LETTER);
    }

    @Test
    void deadLetterCannotTransitionAnywhere() {
        Job job = new Job(UUID.randomUUID(), "image-resize", "{}");
        job.transitionTo(JobStatus.RUNNING);
        job.transitionTo(JobStatus.FAILED);
        job.transitionTo(JobStatus.DEAD_LETTER);

        assertThatThrownBy(() -> job.transitionTo(JobStatus.RUNNING))
                .isInstanceOf(IllegalStateException.class);
    }
}
