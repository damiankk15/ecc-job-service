package com.ecc.job.entity;

/**
 * How the runs of a job are started.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public enum TriggerMode {
    /** By the job's cron schedule while it is active, and on demand. */
    CRON,
    /** On demand only. */
    MANUAL,
}
