package com.ecc.job.service.execution;

import com.ecc.job.entity.Job;
import com.ecc.job.service.execution.handler.AbstractRemoteJobTypeExecutionHandler;

/**
 * Starts the actual work behind a {@link Job} once it's been dispatched to {@link com.ecc.job.entity.JobStatus#RUNNING}. Doesn't return a result
 * directly, since the work happens out of band — completion is always reported later via a {@link JobCompletedEvent}, either published by the
 * implementation itself once its work finishes, or by an inbound HTTP callback from whatever performed the work, as with
 * {@link AbstractRemoteJobTypeExecutionHandler}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public interface JobExecutionTrigger {
    /**
     * Starts the work for {@code job}. Must not block the calling thread for the duration of that work — implementations run (or hand off to) it
     * asynchronously.
     *
     * @param job the job to run, already marked {@link com.ecc.job.entity.JobStatus#RUNNING}
     */
    void trigger(Job job);

    /**
     * Best-effort request to stop the work behind {@code job}. Must not block the calling thread. Since the work may be running out of process
     * (e.g. handed off to a downstream service), there's no guarantee it actually stops — {@code job} is already marked
     * {@link com.ecc.job.entity.JobStatus#CANCELLED} locally regardless of whether this succeeds.
     *
     * @param job the job to stop, already marked {@link com.ecc.job.entity.JobStatus#CANCELLED}, previously
     *     {@link com.ecc.job.entity.JobStatus#RUNNING}
     */
    void cancel(Job job);
}
