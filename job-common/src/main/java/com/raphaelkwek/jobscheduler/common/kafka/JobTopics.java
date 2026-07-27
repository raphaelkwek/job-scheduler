package com.raphaelkwek.jobscheduler.common.kafka;

public final class JobTopics {

    public static final String PENDING = "jobs.pending";
    public static final String COMPLETED = "jobs.completed";
    public static final String DLQ = "jobs.dlq";

    private JobTopics() {
    }
}
