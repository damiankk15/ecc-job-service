package com.ecc.job.entity;

import java.util.Arrays;
import java.util.List;

/**
 * The lifecycle state of a {@link Job}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public enum JobStatus {
    /** The job is waiting for a conflicting job (same type, overlapping scope) to finish. */
    QUEUED,
    /** The job is currently executing. */
    RUNNING,
    /** The job finished successfully. */
    SUCCEEDED,
    /** The job finished with an error. */
    FAILED,
    /** The job was cancelled before it finished. */
    CANCELLED;

    /**
     * Returns whether a job in this status is still active, i.e. {@link #QUEUED} or {@link #RUNNING}: it can still be cancelled, still records log
     * lines, and still blocks other jobs of the same type with an overlapping scope. Every other status is terminal.
     *
     * @return {@code true} for {@link #QUEUED} and {@link #RUNNING}, {@code false} for terminal statuses
     */
    public boolean isActive() {
        return this == QUEUED || this == RUNNING;
    }

    /**
     * Returns every status for which {@link #isActive()} is {@code true}, for queries that select active jobs.
     *
     * @return the active statuses, in declaration order
     */
    public static List<JobStatus> activeStatuses() {
        return Arrays.stream(values()).filter(JobStatus::isActive).toList();
    }
}
