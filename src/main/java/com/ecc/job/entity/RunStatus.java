package com.ecc.job.entity;

import java.util.Arrays;
import java.util.List;

/**
 * The lifecycle state of a {@link JobRun}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public enum RunStatus {
    /** The run is waiting for a conflicting run (same type, overlapping scope) to finish. */
    QUEUED,
    /** The run is executing. */
    RUNNING,
    /** The run finished successfully. */
    SUCCEEDED,
    /** The run finished with an error. */
    FAILED,
    /** The run was cancelled before it finished. */
    CANCELLED;

    /**
     * Returns whether a run in this status is still active, i.e. {@link #QUEUED} or {@link #RUNNING}: it can still be cancelled, still records log
     * lines, and still blocks other runs of the same type with an overlapping scope. Every other status is terminal.
     *
     * @return {@code true} for {@link #QUEUED} and {@link #RUNNING}, {@code false} for terminal statuses
     */
    public boolean isActive() {
        return this == QUEUED || this == RUNNING;
    }

    /**
     * Returns every status for which {@link #isActive()} is {@code true}, for queries that select active runs.
     *
     * @return the active statuses, in declaration order
     */
    public static List<RunStatus> activeStatuses() {
        return Arrays.stream(values()).filter(RunStatus::isActive).toList();
    }
}
