package com.ecc.job.model;

import com.ecc.job.entity.BackfillSource;
import com.ecc.job.entity.JobParams;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.util.List;

/**
 * The parameters of a run: those of its job when it was queued, and the files uploaded with it.
 *
 * @param onlyDue whether a company details update skips the companies whose details are not due
 * @param source where a backfill takes the quote history from
 * @param from first session of a downloaded backfill
 * @param to last session of a downloaded backfill
 * @param files the files uploaded with a run of a stooq file backfill, {@code null} for every other run
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RunParamsModel(Boolean onlyDue, BackfillSource source, LocalDate from, LocalDate to, List<RunFileModel> files) {
    /**
     * Combines the parameters of a run with its files.
     *
     * @param params the parameters of the run
     * @param files the files uploaded with the run, empty when there are none
     * @return the parameters
     */
    public static RunParamsModel of(JobParams params, List<RunFileModel> files) {
        return new RunParamsModel(params.onlyDue(), params.source(), params.from(), params.to(), files.isEmpty() ? null : files);
    }
}
