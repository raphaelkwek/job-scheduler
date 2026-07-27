package com.raphaelkwek.jobscheduler.common.model;

import java.util.UUID;

public class JobEvent {

    private UUID jobId;
    private String type;
    private String payload;

    public JobEvent() {
    }

    public JobEvent(UUID jobId, String type, String payload) {
        this.jobId = jobId;
        this.type = type;
        this.payload = payload;
    }

    public UUID getJobId() {
        return jobId;
    }

    public void setJobId(UUID jobId) {
        this.jobId = jobId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }
}
