package com.ecc.job.service.testcase;

import static com.ecc.job.support.Outcome.returned;
import static com.ecc.job.support.Outcome.thrown;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.ecc.job.dto.JobRequest;
import com.ecc.job.entity.BackfillSource;
import com.ecc.job.entity.JobDefinition;
import com.ecc.job.entity.JobParams;
import com.ecc.job.entity.JobType;
import com.ecc.job.entity.TriggerMode;
import com.ecc.job.exception.ValidationException;
import com.ecc.job.support.Outcome;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;

@Builder
public record ValidateTestCase(
    // input
    JobRequest request,
    // expected results
    Outcome<JobDefinition> expectedDefinition
) {
    private static final String NAME_V = "GPW quotes";
    private static final String WARSAW_V = "Europe/Warsaw";
    private static final String CRON_V = "30 17 * * 1-5";
    private static final LocalDate FROM_V = LocalDate.of(2026, 1, 2);
    private static final LocalDate TODAY_V = LocalDate.of(2026, 12, 6);
    private static final LocalDate TOMORROW_V = LocalDate.of(2026, 12, 7);
    private static final String NO_SOURCE_R = "A backfill needs a source: DOWNLOAD or STOOQ_FILE.";
    private static final String NO_FROM_R = "Choose the first session.";
    private static final String NO_TO_R = "Choose the last session.";
    private static final String FUTURE_TO_R = "The last session cannot be in the future.";
    private static final String TO_BEFORE_FROM_R = "The last session cannot be before the first.";
    private static final String INVALID_CRON_R = "Invalid cron expression: expected 5 fields (minute hour day-of-month month day-of-week), got 2.";
    private static final String NO_CRON_R = "Invalid cron expression: expected 5 fields (minute hour day-of-month month day-of-week), got 0.";
    private static final String UNKNOWN_ZONE_R = "Unknown time zone Mars/Olympus.";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("Backfill without a source", backfillWithoutSourceTestCase()),
                argumentSet("Downloaded backfill without the first session", downloadWithoutFromTestCase()),
                argumentSet("Downloaded backfill without the last session", downloadWithoutToTestCase()),
                argumentSet("Downloaded backfill ending tomorrow", downloadEndingTomorrowTestCase()),
                argumentSet("Downloaded backfill ending before it starts", downloadEndingBeforeStartTestCase()),
                argumentSet("Scheduled job with an invalid cron expression", invalidCronTestCase()),
                argumentSet("Scheduled job without a cron expression", missingCronTestCase()),
                argumentSet("Unknown time zone", unknownTimeZoneTestCase()),

                // positive test cases
                argumentSet("Scheduled company list update", scheduledListUpdateTestCase()),
                argumentSet("Name and scope with spaces and a repeated entry", untrimmedTestCase()),
                argumentSet("Company details update of the due companies", detailsUpdateOnlyDueTestCase()),
                argumentSet("Company details update without parameters", detailsUpdateWithoutParamsTestCase()),
                argumentSet("Manual job with a leftover cron expression", manualWithCronTestCase()),
                argumentSet("Downloaded backfill ending today", downloadEndingTodayTestCase()),
                argumentSet("Stooq file backfill asked to run by a schedule", stooqFileBackfillTestCase())
            );
        }
    }

    private static ValidateTestCase backfillWithoutSourceTestCase() {
        return ValidateTestCase.builder()
            .request(manual(JobType.COMPANY_QUOTES_BACKFILL, JobParams.NONE))
            .expectedDefinition(thrown(ValidationException.class, NO_SOURCE_R))
            .build();
    }

    private static ValidateTestCase downloadWithoutFromTestCase() {
        return ValidateTestCase.builder()
            .request(manual(JobType.COMPANY_QUOTES_BACKFILL, download(null, TODAY_V)))
            .expectedDefinition(thrown(ValidationException.class, NO_FROM_R))
            .build();
    }

    private static ValidateTestCase downloadWithoutToTestCase() {
        return ValidateTestCase.builder()
            .request(manual(JobType.INDEX_QUOTES_BACKFILL, download(FROM_V, null)))
            .expectedDefinition(thrown(ValidationException.class, NO_TO_R))
            .build();
    }

    private static ValidateTestCase downloadEndingTomorrowTestCase() {
        return ValidateTestCase.builder()
            .request(manual(JobType.COMPANY_QUOTES_BACKFILL, download(FROM_V, TOMORROW_V)))
            .expectedDefinition(thrown(ValidationException.class, FUTURE_TO_R))
            .build();
    }

    private static ValidateTestCase downloadEndingBeforeStartTestCase() {
        return ValidateTestCase.builder()
            .request(manual(JobType.COMPANY_QUOTES_BACKFILL, download(TODAY_V, FROM_V)))
            .expectedDefinition(thrown(ValidationException.class, TO_BEFORE_FROM_R))
            .build();
    }

    private static ValidateTestCase invalidCronTestCase() {
        return ValidateTestCase.builder()
            .request(request(NAME_V, JobType.COMPANY_QUOTES_UPDATE, List.of("GPW"), null, TriggerMode.CRON, "30 17", WARSAW_V))
            .expectedDefinition(thrown(ValidationException.class, INVALID_CRON_R))
            .build();
    }

    private static ValidateTestCase missingCronTestCase() {
        return ValidateTestCase.builder()
            .request(request(NAME_V, JobType.COMPANY_QUOTES_UPDATE, List.of("GPW"), null, TriggerMode.CRON, null, WARSAW_V))
            .expectedDefinition(thrown(ValidationException.class, NO_CRON_R))
            .build();
    }

    private static ValidateTestCase unknownTimeZoneTestCase() {
        return ValidateTestCase.builder()
            .request(request(NAME_V, JobType.COMPANY_QUOTES_UPDATE, List.of("GPW"), null, TriggerMode.CRON, CRON_V, "Mars/Olympus"))
            .expectedDefinition(thrown(ValidationException.class, UNKNOWN_ZONE_R))
            .build();
    }

    private static ValidateTestCase scheduledListUpdateTestCase() {
        return ValidateTestCase.builder()
            .request(request(NAME_V, JobType.COMPANY_LIST_UPDATE, List.of("GPW", "NC"), null, TriggerMode.CRON, CRON_V, WARSAW_V))
            .expectedDefinition(
                returned(
                    new JobDefinition(
                        NAME_V,
                        JobType.COMPANY_LIST_UPDATE,
                        List.of("GPW", "NC"),
                        JobParams.NONE,
                        TriggerMode.CRON,
                        CRON_V,
                        WARSAW_V,
                        true
                    )
                )
            )
            .build();
    }

    private static ValidateTestCase untrimmedTestCase() {
        return ValidateTestCase.builder()
            .request(
                request(
                    "  " + NAME_V + " ",
                    JobType.COMPANY_QUOTES_UPDATE,
                    List.of(" CDR", "PKN ", "CDR"),
                    null,
                    TriggerMode.CRON,
                    " " + CRON_V + " ",
                    " " + WARSAW_V
                )
            )
            .expectedDefinition(
                returned(
                    new JobDefinition(
                        NAME_V,
                        JobType.COMPANY_QUOTES_UPDATE,
                        List.of("CDR", "PKN"),
                        JobParams.NONE,
                        TriggerMode.CRON,
                        CRON_V,
                        WARSAW_V,
                        true
                    )
                )
            )
            .build();
    }

    private static ValidateTestCase detailsUpdateOnlyDueTestCase() {
        return ValidateTestCase.builder()
            .request(manual(JobType.COMPANY_DETAILS_UPDATE, new JobParams(true, BackfillSource.DOWNLOAD, FROM_V, TODAY_V)))
            .expectedDefinition(returned(manualDefinition(JobType.COMPANY_DETAILS_UPDATE, new JobParams(true, null, null, null))))
            .build();
    }

    private static ValidateTestCase detailsUpdateWithoutParamsTestCase() {
        return ValidateTestCase.builder()
            .request(manual(JobType.COMPANY_DETAILS_UPDATE, null))
            .expectedDefinition(returned(manualDefinition(JobType.COMPANY_DETAILS_UPDATE, new JobParams(false, null, null, null))))
            .build();
    }

    private static ValidateTestCase manualWithCronTestCase() {
        return ValidateTestCase.builder()
            .request(
                request(NAME_V, JobType.SCORING_RECALC, List.of("GPW"), new JobParams(true, null, null, null), TriggerMode.MANUAL, "30 17", WARSAW_V)
            )
            .expectedDefinition(returned(manualDefinition(JobType.SCORING_RECALC, JobParams.NONE)))
            .build();
    }

    private static ValidateTestCase downloadEndingTodayTestCase() {
        return ValidateTestCase.builder()
            .request(manual(JobType.COMPANY_QUOTES_BACKFILL, new JobParams(true, BackfillSource.DOWNLOAD, FROM_V, TODAY_V)))
            .expectedDefinition(returned(manualDefinition(JobType.COMPANY_QUOTES_BACKFILL, download(FROM_V, TODAY_V))))
            .build();
    }

    private static ValidateTestCase stooqFileBackfillTestCase() {
        return ValidateTestCase.builder()
            .request(
                request(
                    NAME_V,
                    JobType.INDEX_QUOTES_BACKFILL,
                    List.of("GPW"),
                    new JobParams(null, BackfillSource.STOOQ_FILE, FROM_V, TODAY_V),
                    TriggerMode.CRON,
                    CRON_V,
                    WARSAW_V
                )
            )
            .expectedDefinition(returned(manualDefinition(JobType.INDEX_QUOTES_BACKFILL, new JobParams(null, BackfillSource.STOOQ_FILE, null, null))))
            .build();
    }

    private static JobRequest manual(JobType jobType, JobParams params) {
        return request(NAME_V, jobType, List.of("GPW"), params, TriggerMode.MANUAL, null, WARSAW_V);
    }

    private static JobDefinition manualDefinition(JobType jobType, JobParams params) {
        return new JobDefinition(NAME_V, jobType, List.of("GPW"), params, TriggerMode.MANUAL, null, WARSAW_V, true);
    }

    private static JobParams download(LocalDate from, LocalDate to) {
        return new JobParams(null, BackfillSource.DOWNLOAD, from, to);
    }

    private static JobRequest request(
        String name,
        JobType jobType,
        List<String> scope,
        JobParams params,
        TriggerMode triggerMode,
        String cronExpression,
        String timeZone
    ) {
        return new JobRequest(name, jobType, scope, params, triggerMode, cronExpression, timeZone, true);
    }
}
