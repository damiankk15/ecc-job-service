package com.ecc.job.entity;

/**
 * What started a run.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public enum RunTrigger {
    /** The job's cron schedule. */
    SCHEDULED,
    /** A user, with "run now". */
    MANUAL,
}
