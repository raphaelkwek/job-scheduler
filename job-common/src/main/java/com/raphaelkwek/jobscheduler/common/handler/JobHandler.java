package com.raphaelkwek.jobscheduler.common.handler;

public interface JobHandler {

    String jobType();

    String execute(String payload) throws Exception;
}
