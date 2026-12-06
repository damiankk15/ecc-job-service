package com.ecc.job.service.execution.testcase;

import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobType;
import com.ecc.job.service.execution.handler.JobTypeExecutionHandler;

public record RecordingHandler(JobType supports) implements JobTypeExecutionHandler {
    @Override
    public void trigger(JobRun run) {}

    @Override
    public void cancel(JobRun run) {}
}
