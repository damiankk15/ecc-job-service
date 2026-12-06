package com.ecc.job.entity;

/**
 * Where a quotes backfill takes the quote history from.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public enum BackfillSource {
    /** Downloaded from the quote provider, for the sessions of a date range. */
    DOWNLOAD,
    /** Daily CSVs exported from stooq.pl, one per scope entry, uploaded with every run; such a job has no schedule. */
    STOOQ_FILE,
}
