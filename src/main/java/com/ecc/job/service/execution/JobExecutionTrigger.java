package com.ecc.job.service.execution;

import com.ecc.job.entity.JobRun;

/**
 * Hands a run off to whatever executes it, and tells it when the run is cancelled. The executor reports the logs, progress and completion of
 * the run back asynchronously (see {@link RunCompletedEvent}).
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public interface JobExecutionTrigger {
    /**
     * Starts executing a run that was just moved to running.
     *
     * @param run the run
     */
    void trigger(JobRun run);

    /**
     * Tells the executor of a running run that it was cancelled.
     *
     * @param run the cancelled run
     */
    void cancel(JobRun run);
}
