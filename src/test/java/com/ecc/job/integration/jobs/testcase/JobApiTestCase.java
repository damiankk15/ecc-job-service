package com.ecc.job.integration.jobs.testcase;

import static com.ecc.job.integration.support.AbstractJobServiceIntegrationTest.CRON_V;
import static com.ecc.job.integration.support.AbstractJobServiceIntegrationTest.scheduledJob;
import static com.ecc.job.integration.support.ResultMatchers.matchAll;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.ecc.job.dto.JobRequest;
import com.ecc.job.entity.JobType;
import com.ecc.job.integration.support.Fixture;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultMatcher;

@Builder
public record JobApiTestCase(
    // input
    JobRequest existingJob,
    Function<Fixture, RequestBuilder> request,
    // expected results
    HttpStatus expectedStatus,
    ResultMatcher expectedBody
) {
    private static final String JOBS_PATH_V = "/api/jobs";
    private static final String JOB_PATH_V = "/api/jobs/{jobId}";
    private static final String VALIDATION_ERROR_V = "VALIDATION_ERROR";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("Create a job without a scope", createWithoutScopeTestCase()),
                argumentSet("Create a backfill without a source", createBackfillWithoutSourceTestCase()),
                argumentSet("Create a scheduled job with an invalid cron expression", createWithInvalidCronTestCase()),
                argumentSet("Create a job from a malformed body", createFromMalformedBodyTestCase()),
                argumentSet("Read a job that does not exist", readMissingTestCase()),
                argumentSet("Replace a job with another job type", replaceWithOtherTypeTestCase()),
                argumentSet("List jobs filtered by an unknown field", filterByUnknownFieldTestCase()),
                argumentSet("List jobs sorted by the scope", sortByScopeTestCase()),

                // positive test cases
                argumentSet("Create a scheduled job", createScheduledTestCase()),
                argumentSet("Create a stooq file backfill asked to run by a schedule", createStooqFileBackfillTestCase()),
                argumentSet("Read a job that never ran", readTestCase()),
                argumentSet("Replace a job", replaceTestCase()),
                argumentSet("Pause a job", pauseTestCase()),
                argumentSet("Delete a job that never ran", deleteTestCase()),
                argumentSet("Search jobs by name", searchTestCase()),
                argumentSet("List jobs filtered by scope and trigger mode", filterTestCase())
            );
        }
    }

    private static JobApiTestCase createWithoutScopeTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("create-without-scope"))
            .request(fixture -> postJson(JOBS_PATH_V, jobJson("No scope", "COMPANY_LIST_UPDATE", "[]", "null", "MANUAL", null)))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(matchAll(jsonPath("$.status").value(VALIDATION_ERROR_V), jsonPath("$.errors[0].field").value("scope")))
            .build();
    }

    private static JobApiTestCase createBackfillWithoutSourceTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("create-backfill-without-source"))
            .request(fixture -> postJson(JOBS_PATH_V, jobJson("Backfill", "COMPANY_QUOTES_BACKFILL", "[\"CDR\"]", "{}", "MANUAL", null)))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(
                matchAll(
                    jsonPath("$.status").value(VALIDATION_ERROR_V),
                    jsonPath("$.errors[0].field").value("params"),
                    jsonPath("$.errors[0].message").value("A backfill needs a source: DOWNLOAD or STOOQ_FILE.")
                )
            )
            .build();
    }

    private static JobApiTestCase createWithInvalidCronTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("create-with-invalid-cron"))
            .request(fixture -> postJson(JOBS_PATH_V, jobJson("Invalid cron", "COMPANY_QUOTES_UPDATE", "[\"GPW\"]", "null", "CRON", "30 17")))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(matchAll(jsonPath("$.status").value(VALIDATION_ERROR_V), jsonPath("$.errors[0].field").value("cronExpression")))
            .build();
    }

    private static JobApiTestCase createFromMalformedBodyTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("create-from-malformed-body"))
            .request(fixture -> postJson(JOBS_PATH_V, "{not-valid-json"))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(matchAll(jsonPath("$.status").value(VALIDATION_ERROR_V), jsonPath("$.errors[0].code").value("INVALID_REQUEST")))
            .build();
    }

    private static JobApiTestCase readMissingTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("read-missing"))
            .request(fixture -> get(JOB_PATH_V, Long.MAX_VALUE))
            .expectedStatus(HttpStatus.NOT_FOUND)
            .expectedBody(jsonPath("$.status").value("NOT_FOUND_ERROR"))
            .build();
    }

    private static JobApiTestCase replaceWithOtherTypeTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("replace-with-other-type"))
            .request(fixture -> putJson(fixture.jobId(), jobJson("Other type", "SCORING_RECALC", "[\"GPW\"]", "null", "MANUAL", null)))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(
                matchAll(jsonPath("$.errors[0].field").value("jobType"), jsonPath("$.errors[0].message").value("The job type cannot change."))
            )
            .build();
    }

    private static JobApiTestCase filterByUnknownFieldTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("filter-by-unknown-field"))
            .request(fixture -> get(JOBS_PATH_V).param("filter", "[{\"field\":\"password\",\"operator\":\"equals\",\"value\":\"x\"}]"))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(jsonPath("$.errors[0].message").value("Cannot filter by 'password'"))
            .build();
    }

    private static JobApiTestCase sortByScopeTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("sort-by-scope"))
            .request(fixture -> get(JOBS_PATH_V).param("sort", "scope,asc"))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(jsonPath("$.errors[0].message").value("Cannot sort by 'scope'"))
            .build();
    }

    private static JobApiTestCase createScheduledTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("create-scheduled"))
            .request(fixture -> postJson(JOBS_PATH_V, jobJson("Evening quotes", "COMPANY_QUOTES_UPDATE", "[\"GPW\",\"NC\"]", "null", "CRON", CRON_V)))
            .expectedStatus(HttpStatus.CREATED)
            .expectedBody(
                matchAll(
                    jsonPath("$.status").value("OK"),
                    jsonPath("$.data.name").value("Evening quotes"),
                    jsonPath("$.data.triggerMode").value("CRON"),
                    jsonPath("$.data.cronExpression").value(CRON_V),
                    jsonPath("$.data.nextRunAt").value(notNullValue()),
                    jsonPath("$.data.lastRun").value(nullValue()),
                    jsonPath("$.data.createdBy").value("mock-user"),
                    jsonPath("$.data._links.runs.href").value(notNullValue()),
                    jsonPath("$.data._links.run-now.href").value(endsWith("/run-now"))
                )
            )
            .build();
    }

    private static JobApiTestCase createStooqFileBackfillTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("create-stooq-file-backfill"))
            .request(fixture ->
                postJson(JOBS_PATH_V, jobJson("Stooq history", "INDEX_QUOTES_BACKFILL", "[\"GPW\"]", "{\"source\":\"STOOQ_FILE\"}", "CRON", CRON_V))
            )
            .expectedStatus(HttpStatus.CREATED)
            .expectedBody(
                matchAll(
                    jsonPath("$.data.triggerMode").value("MANUAL"),
                    jsonPath("$.data.cronExpression").value(nullValue()),
                    jsonPath("$.data.nextRunAt").value(nullValue()),
                    jsonPath("$.data.params.source").value("STOOQ_FILE")
                )
            )
            .build();
    }

    private static JobApiTestCase readTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("read"))
            .request(fixture -> get(JOB_PATH_V, fixture.jobId()))
            .expectedStatus(HttpStatus.OK)
            .expectedBody(
                matchAll(
                    jsonPath("$.data.name").value("read"),
                    jsonPath("$.data.jobType").value("COMPANY_LIST_UPDATE"),
                    jsonPath("$.data.scope[0]").value("GPW-read"),
                    jsonPath("$.data.active").value(true),
                    jsonPath("$.data.lastRun").value(nullValue())
                )
            )
            .build();
    }

    private static JobApiTestCase replaceTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("replace"))
            .request(fixture -> putJson(fixture.jobId(), jobJson("Renamed", "COMPANY_LIST_UPDATE", "[\"NC\"]", "null", "MANUAL", null)))
            .expectedStatus(HttpStatus.OK)
            .expectedBody(
                matchAll(
                    jsonPath("$.data.name").value("Renamed"),
                    jsonPath("$.data.scope[0]").value("NC"),
                    jsonPath("$.data.triggerMode").value("MANUAL"),
                    jsonPath("$.data.nextRunAt").value(nullValue())
                )
            )
            .build();
    }

    private static JobApiTestCase pauseTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("pause"))
            .request(fixture -> patch(JOB_PATH_V, fixture.jobId()).contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
            .expectedStatus(HttpStatus.OK)
            .expectedBody(matchAll(jsonPath("$.data.active").value(false), jsonPath("$.data.nextRunAt").value(nullValue())))
            .build();
    }

    private static JobApiTestCase deleteTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("delete"))
            .request(fixture -> delete(JOB_PATH_V, fixture.jobId()))
            .expectedStatus(HttpStatus.NO_CONTENT)
            .expectedBody(content().string(""))
            .build();
    }

    private static JobApiTestCase searchTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("Needle-search"))
            .request(fixture -> get(JOBS_PATH_V).param("q", "needle-SEARCH"))
            .expectedStatus(HttpStatus.OK)
            .expectedBody(matchAll(jsonPath("$.data.page.totalElements").value(1), jsonPath("$.data._embedded.items[0].name").value("Needle-search")))
            .build();
    }

    private static JobApiTestCase filterTestCase() {
        return JobApiTestCase.builder()
            .existingJob(existing("filter"))
            .request(fixture ->
                get(JOBS_PATH_V).param(
                    "filter",
                    "[{\"field\":\"scope\",\"operator\":\"equals\",\"value\":\"GPW-filter\"},{\"field\":\"triggerMode\",\"operator\":\"is\",\"value\":\"CRON\"}]"
                )
            )
            .expectedStatus(HttpStatus.OK)
            .expectedBody(matchAll(jsonPath("$.data.page.totalElements").value(1), jsonPath("$.data._embedded.items[0].name").value("filter")))
            .build();
    }

    private static JobRequest existing(String name) {
        return scheduledJob(name, JobType.COMPANY_LIST_UPDATE, List.of("GPW-" + name));
    }

    private static RequestBuilder postJson(String path, String body) {
        return post(path).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static RequestBuilder putJson(long jobId, String body) {
        return put(JOB_PATH_V, jobId).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String jobJson(String name, String jobType, String scope, String params, String triggerMode, String cronExpression) {
        String cron = cronExpression == null ? "null" : "\"" + cronExpression + "\"";

        return (
            "{\"name\":\"" +
            name +
            "\",\"jobType\":\"" +
            jobType +
            "\",\"scope\":" +
            scope +
            ",\"params\":" +
            params +
            ",\"triggerMode\":\"" +
            triggerMode +
            "\",\"cronExpression\":" +
            cron +
            ",\"timeZone\":\"Europe/Warsaw\",\"active\":true}"
        );
    }
}
