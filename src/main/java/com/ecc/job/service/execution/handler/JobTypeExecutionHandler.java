package com.ecc.job.service.execution.handler;

import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobType;
import com.ecc.job.service.execution.DelegatingJobExecutionTrigger;

/**
 * Starts the actual work behind jobs of one particular {@link JobType}. {@link DelegatingJobExecutionTrigger} collects every bean implementing this
 * interface and dispatches each job to whichever one declares it {@link #supports()}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public interface JobTypeExecutionHandler {
    /**
     * Returns the job type this handler starts work for.
     *
     * @return the supported job type
     */
    JobType supports();

    /**
     * Starts the work for {@code run}. Must not block the calling thread for the duration of that work — implementations run (or hand off to) it
     * asynchronously.
     *
     * @param run the run to execute, already marked {@link com.ecc.job.entity.RunStatus#RUNNING}; {@code run.getJobType()} always equals
     *     {@link #supports()}
     */
    void trigger(JobRun run);

    /**
     * Best-effort request to stop the work behind {@code run}. Must not block the calling thread.
     *
     * @param run the run to stop, already marked {@link com.ecc.job.entity.RunStatus#CANCELLED}; {@code run.getJobType()} always equals
     *     {@link #supports()}
     */
    void cancel(JobRun run);
}
