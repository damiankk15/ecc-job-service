package com.ecc.job.service;

import com.ecc.job.dto.JobRequest;
import com.ecc.job.entity.BackfillSource;
import com.ecc.job.entity.JobDefinition;
import com.ecc.job.entity.JobParams;
import com.ecc.job.entity.JobType;
import com.ecc.job.entity.TriggerMode;
import com.ecc.job.exception.ValidationException;
import com.ecc.job.service.schedule.CronSchedule;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Checks the rules of a job that depend on its type and turns a valid request into a {@link JobDefinition}: the parameters each type takes,
 * the session range of a downloaded backfill, the schedule and its time zone. A stooq file backfill always runs on demand only, since every
 * run needs its own files.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Component
public class JobDefinitionValidator {

    private static final String PARAMS = "params";

    private final Clock clock;

    /**
     * Creates the validator.
     *
     * @param clock the clock "today" is read from, for the last session of a downloaded backfill
     */
    public JobDefinitionValidator(Clock clock) {
        this.clock = clock;
    }

    /**
     * Checks a request and normalizes it: the name and the scope entries trimmed, duplicate scope entries removed, the parameters the type does
     * not take dropped, the schedule of a manual job removed.
     *
     * @param request the body of the request, already checked for the required fields
     * @return the settings of the job
     * @throws ValidationException naming the field when a rule of the job type is broken
     */
    public JobDefinition validate(JobRequest request) {
        JobType jobType = request.jobType();
        JobParams params = params(jobType, request.params() != null ? request.params() : JobParams.NONE);
        TriggerMode triggerMode = params.isStooqFile() ? TriggerMode.MANUAL : request.triggerMode();
        String timeZone = timeZone(request.timeZone());
        String cronExpression = triggerMode == TriggerMode.CRON ? cronExpression(request.cronExpression()) : null;
        List<String> scope = List.copyOf(new LinkedHashSet<>(request.scope().stream().map(String::trim).toList()));

        return new JobDefinition(request.name().trim(), jobType, scope, params, triggerMode, cronExpression, timeZone, request.active());
    }

    private JobParams params(JobType jobType, JobParams params) {
        if (jobType == JobType.COMPANY_DETAILS_UPDATE) {
            return new JobParams(Boolean.TRUE.equals(params.onlyDue()), null, null, null);
        }

        if (!jobType.isBackfill()) {
            return JobParams.NONE;
        }

        if (params.source() == null) {
            throw new ValidationException(PARAMS, "A backfill needs a source: DOWNLOAD or STOOQ_FILE.");
        }

        if (params.source() == BackfillSource.STOOQ_FILE) {
            return new JobParams(null, BackfillSource.STOOQ_FILE, null, null);
        }

        return new JobParams(null, BackfillSource.DOWNLOAD, from(params), to(params));
    }

    private static LocalDate from(JobParams params) {
        if (params.from() == null) {
            throw new ValidationException(PARAMS, "Choose the first session.");
        }

        return params.from();
    }

    private LocalDate to(JobParams params) {
        if (params.to() == null) {
            throw new ValidationException(PARAMS, "Choose the last session.");
        }

        if (params.to().isAfter(LocalDate.now(clock))) {
            throw new ValidationException(PARAMS, "The last session cannot be in the future.");
        }

        if (params.to().isBefore(params.from())) {
            throw new ValidationException(PARAMS, "The last session cannot be before the first.");
        }

        return params.to();
    }

    private static String cronExpression(String expression) {
        try {
            CronSchedule.parse(expression);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("cronExpression", "Invalid cron expression: " + e.getMessage() + ".");
        }

        return expression.trim();
    }

    private static String timeZone(String timeZone) {
        try {
            return ZoneId.of(timeZone.trim()).getId();
        } catch (DateTimeException e) {
            throw new ValidationException("timeZone", "Unknown time zone " + timeZone + ".");
        }
    }
}
