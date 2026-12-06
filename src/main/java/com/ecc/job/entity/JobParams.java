package com.ecc.job.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.LocalDate;

/**
 * The parameters of a job by its type, stored with the job and copied to each of its runs: {@code onlyDue} for a company details update,
 * {@code source} and the session range {@code from}–{@code to} for a backfill. The parameters a type does not take are {@code null}.
 *
 * @param onlyDue whether a company details update skips the companies whose details are not due
 * @param source where a backfill takes the quote history from
 * @param from first session of a downloaded backfill
 * @param to last session of a downloaded backfill
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Embeddable
@JsonInclude(JsonInclude.Include.NON_NULL)
public record JobParams(
    @Column(name = "param_only_due") Boolean onlyDue,
    @Enumerated(EnumType.STRING) @Column(name = "param_source") BackfillSource source,
    @Column(name = "param_from") LocalDate from,
    @Column(name = "param_to") LocalDate to
) {
    /** The parameters of the types that take none. */
    public static final JobParams NONE = new JobParams(null, null, null, null);

    /**
     * Tells whether these are the parameters of a backfill from uploaded stooq files, whose runs need one file per scope entry.
     *
     * @return {@code true} when {@link #source} is {@link BackfillSource#STOOQ_FILE}
     */
    @JsonIgnore
    public boolean isStooqFile() {
        return source == BackfillSource.STOOQ_FILE;
    }
}
