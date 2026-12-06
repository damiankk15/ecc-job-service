package com.ecc.job.dto;

import com.ecc.job.entity.JobParams;
import java.util.List;

/**
 * Request body posted to a downstream service's job-type-specific endpoint to start a run. The downstream service reports the logs, progress
 * and completion of the run back to the internal run API.
 *
 * @param jobId the id of the run, under the name the company-service reads it by; equal to {@code runId}
 * @param runId the id of the run to execute
 * @param scope the market codes or company symbols to act on
 * @param params the parameters of the run
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record TriggerJobRequest(Long jobId, Long runId, List<String> scope, JobParams params) {
    /**
     * Creates the request for a run.
     *
     * @param runId the run id
     * @param scope the scope of the run
     * @param params the parameters of the run
     * @return the request
     */
    public static TriggerJobRequest of(Long runId, List<String> scope, JobParams params) {
        return new TriggerJobRequest(runId, runId, scope, params);
    }
}
