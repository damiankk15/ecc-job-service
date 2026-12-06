package com.ecc.job.dto;

import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobParams;
import com.ecc.job.entity.JobType;
import com.ecc.job.entity.TriggerMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Body of creating ({@code POST}) or replacing ({@code PUT}) a job. The rules that depend on the job type (its parameters, the schedule of a
 * stooq file backfill) are checked by the service.
 *
 * @param name the name shown in the lists
 * @param jobType what the job does; a {@code PUT} cannot change it
 * @param scope market codes or company symbols, by job type
 * @param params the parameters of the job type, {@code null} or {@code {}} for the types without parameters
 * @param triggerMode whether the job runs by its schedule or on demand only
 * @param cronExpression the 5-field schedule of a {@link TriggerMode#CRON} job; ignored for a manual one
 * @param timeZone the time zone the schedule is read in, e.g. {@code Europe/Warsaw}
 * @param active whether the schedule is on
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record JobRequest(
    @NotBlank @Size(max = Job.NAME_MAX_LENGTH) String name,
    @NotNull JobType jobType,
    @NotEmpty List<@NotBlank String> scope,
    JobParams params,
    @NotNull TriggerMode triggerMode,
    String cronExpression,
    @NotBlank String timeZone,
    @NotNull Boolean active
) {}
