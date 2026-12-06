package com.ecc.job.entity;

import java.util.List;

/**
 * The settings of a job a user creates or changes, already validated: what the job does and when it runs.
 *
 * @param name the name shown in the lists
 * @param jobType what the job does
 * @param scope market codes or company symbols, by job type
 * @param params the parameters of the job type
 * @param triggerMode whether the job runs by its schedule or on demand only
 * @param cronExpression the schedule (5 fields: minute hour day-of-month month day-of-week) of a {@link TriggerMode#CRON} job, else {@code null}
 * @param timeZone the time zone the schedule is read in
 * @param active whether the schedule is on; a paused job still runs on demand
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record JobDefinition(
    String name,
    JobType jobType,
    List<String> scope,
    JobParams params,
    TriggerMode triggerMode,
    String cronExpression,
    String timeZone,
    boolean active
) {
    public JobDefinition {
        scope = List.copyOf(scope);
    }
}
