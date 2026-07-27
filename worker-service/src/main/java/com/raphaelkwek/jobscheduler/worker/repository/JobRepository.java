package com.raphaelkwek.jobscheduler.worker.repository;

import com.raphaelkwek.jobscheduler.common.model.Job;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JobRepository extends JpaRepository<Job, UUID> {
}
