package com.ecc.job.model;

import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.RunStatus;
import java.time.Instant;

/**
 * The latest run of a job, as shown in the job list.
 *
 * @param id the run id
 * @param runStatus the lifecycle state of the run
 * @param queuedAt when the run was queued
 * @param finishedAt when the run finished, {@code null} while active
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record JobRunSummary(long id, RunStatus runStatus, Instant queuedAt, Instant finishedAt) {
    /**
     * Summarizes a run.
     *
     * @param run the run
     * @return its summary
     */
    public static JobRunSummary of(JobRun run) {
        return new JobRunSummary(run.getId(), run.getRunStatus(), run.getQueuedAt(), run.getFinishedAt());
    }
}
