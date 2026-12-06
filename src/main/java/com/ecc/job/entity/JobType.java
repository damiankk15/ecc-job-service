package com.ecc.job.entity;

/**
 * What a job does. A job's scope is a list of market codes or of company symbols, depending on its type.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public enum JobType {
    /** Refreshes the list of companies of the markets in scope: new, renamed and delisted companies. Scope: markets. */
    COMPANY_LIST_UPDATE,
    /** Refreshes the financial results, shareholders and details of the companies in scope. Scope: companies. */
    COMPANY_DETAILS_UPDATE,
    /** Loads the quotes of the last session of every company of the markets in scope. Scope: markets. */
    COMPANY_QUOTES_UPDATE,
    /** Loads the quote of the last session of the main index of every market in scope. Scope: markets. */
    INDEX_QUOTES_UPDATE,
    /** Loads the quote history of the companies in scope, downloaded or from uploaded stooq files. Scope: companies. */
    COMPANY_QUOTES_BACKFILL,
    /** Loads the quote history of the main index of the markets in scope, downloaded or from uploaded stooq files. Scope: markets. */
    INDEX_QUOTES_BACKFILL,
    /** Recalculates the market direction, group ranks, metrics and CAN SLIM scores of every company of the markets in scope. Scope: markets. */
    SCORING_RECALC;

    /**
     * Tells whether this type loads a quote history, which takes a {@link BackfillSource}.
     *
     * @return {@code true} for the two backfills
     */
    public boolean isBackfill() {
        return this == COMPANY_QUOTES_BACKFILL || this == INDEX_QUOTES_BACKFILL;
    }
}
