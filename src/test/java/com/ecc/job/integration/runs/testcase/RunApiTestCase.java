package com.ecc.job.integration.runs.testcase;

import static com.ecc.job.integration.support.AbstractJobServiceIntegrationTest.manualJob;
import static com.ecc.job.integration.support.ResultMatchers.matchAll;
import static org.hamcrest.Matchers.endsWith;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.ecc.job.dto.JobRequest;
import com.ecc.job.entity.JobParams;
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
public record RunApiTestCase(
    // input
    JobRequest existingJob,
    Function<Fixture, RequestBuilder> request,
    // expected results
    HttpStatus expectedStatus,
    ResultMatcher expectedBody
) {
    private static final String RUN_PATH_V = "/api/job-runs/{runId}";
    private static final String INVALID_STATE_V = "INVALID_STATE";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("Run a job that is already running", runAgainTestCase()),
                argumentSet("Delete a job with an active run", deleteRunningJobTestCase()),
                argumentSet("Read a run that does not exist", readMissingRunTestCase()),
                argumentSet("Report negative progress", negativeProgressTestCase()),

                // positive test cases
                argumentSet("Read a running run", readRunTestCase()),
                argumentSet("Cancel a running run", cancelTestCase()),
                argumentSet("Read the job of a running run", readJobTestCase()),
                argumentSet("List the runs of a job", listJobRunsTestCase()),
                argumentSet("List the running runs of all jobs filtered by job", listRunsTestCase()),
                argumentSet("Read the log of a run", readLogsTestCase()),
                argumentSet("Report a warning", appendWarningTestCase()),
                argumentSet("Report progress on the former path", progressOnFormerPathTestCase()),
                argumentSet("Read the files of a run without uploads", filesWithoutUploadsTestCase()),
                argumentSet("Report completion", completeTestCase())
            );
        }
    }

    private static RunApiTestCase runAgainTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("run-again"))
            .request(fixture -> post("/api/jobs/{jobId}/run-now", fixture.jobId()))
            .expectedStatus(HttpStatus.CONFLICT)
            .expectedBody(
                matchAll(jsonPath("$.status").value(INVALID_STATE_V), jsonPath("$.errors[0].message").value("\"run-again\" is already running."))
            )
            .build();
    }

    private static RunApiTestCase deleteRunningJobTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("delete-running"))
            .request(fixture -> delete("/api/jobs/{jobId}", fixture.jobId()))
            .expectedStatus(HttpStatus.CONFLICT)
            .expectedBody(
                matchAll(
                    jsonPath("$.status").value(INVALID_STATE_V),
                    jsonPath("$.errors[0].message").value("The job has a run in progress. Cancel it first.")
                )
            )
            .build();
    }

    private static RunApiTestCase readMissingRunTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("read-missing-run"))
            .request(fixture -> get(RUN_PATH_V, Long.MAX_VALUE))
            .expectedStatus(HttpStatus.NOT_FOUND)
            .expectedBody(jsonPath("$.errors[0].message").value("Run with id " + Long.MAX_VALUE + " not found"))
            .build();
    }

    private static RunApiTestCase negativeProgressTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("negative-progress"))
            .request(fixture -> postJson("/internal/job-runs/{runId}/progress", fixture.runId(), "{\"processedItems\":-1}"))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(jsonPath("$.errors[0].field").value("processedItems"))
            .build();
    }

    private static RunApiTestCase readRunTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("read-run"))
            .request(fixture -> get(RUN_PATH_V, fixture.runId()))
            .expectedStatus(HttpStatus.OK)
            .expectedBody(
                matchAll(
                    jsonPath("$.data.runStatus").value("RUNNING"),
                    jsonPath("$.data.trigger").value("MANUAL"),
                    jsonPath("$.data.triggeredBy").value("mock-user"),
                    jsonPath("$.data.scope[0]").value("GPW-read-run"),
                    jsonPath("$.data.totalItems").value(1),
                    jsonPath("$.data._links.job.href").exists(),
                    jsonPath("$.data._links.cancel.href").value(endsWith("/cancel")),
                    jsonPath("$.data._links.logs-stream.href").value(endsWith("/logs/stream"))
                )
            )
            .build();
    }

    private static RunApiTestCase cancelTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("cancel"))
            .request(fixture -> post(RUN_PATH_V + "/cancel", fixture.runId()))
            .expectedStatus(HttpStatus.OK)
            .expectedBody(
                matchAll(
                    jsonPath("$.data.runStatus").value("CANCELLED"),
                    jsonPath("$.data.finishedAt").exists(),
                    jsonPath("$.data._links.cancel").doesNotExist()
                )
            )
            .build();
    }

    private static RunApiTestCase readJobTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("read-job"))
            .request(fixture -> get("/api/jobs/{jobId}", fixture.jobId()))
            .expectedStatus(HttpStatus.OK)
            .expectedBody(jsonPath("$.data.lastRun.runStatus").value("RUNNING"))
            .build();
    }

    private static RunApiTestCase listJobRunsTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("list-job-runs"))
            .request(fixture -> get("/api/jobs/{jobId}/runs", fixture.jobId()))
            .expectedStatus(HttpStatus.OK)
            .expectedBody(matchAll(jsonPath("$.data.page.totalElements").value(1), jsonPath("$.data._embedded.items[0].runStatus").value("RUNNING")))
            .build();
    }

    private static RunApiTestCase listRunsTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("list-runs"))
            .request(fixture ->
                get("/api/job-runs").param(
                    "filter",
                    "[{\"field\":\"jobId\",\"operator\":\"=\",\"value\":" +
                        fixture.jobId() +
                        "},{\"field\":\"runStatus\",\"operator\":\"is\",\"value\":\"RUNNING\"}]"
                )
            )
            .expectedStatus(HttpStatus.OK)
            .expectedBody(jsonPath("$.data.page.totalElements").value(1))
            .build();
    }

    private static RunApiTestCase readLogsTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("read-logs"))
            .request(fixture -> get(RUN_PATH_V + "/logs", fixture.runId()))
            .expectedStatus(HttpStatus.OK)
            .expectedBody(matchAll(jsonPath("$.status").value("OK"), jsonPath("$.data.page.size").value(1000)))
            .build();
    }

    private static RunApiTestCase appendWarningTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("append-warning"))
            .request(fixture ->
                postJson("/internal/job-runs/{runId}/logs", fixture.runId(), "{\"logLevel\":\"WARN\",\"message\":\"CDR: no quotes\"}")
            )
            .expectedStatus(HttpStatus.CREATED)
            .expectedBody(matchAll(jsonPath("$.data.level").value("WARN"), jsonPath("$.data.message").value("CDR: no quotes")))
            .build();
    }

    private static RunApiTestCase progressOnFormerPathTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("progress-former-path"))
            .request(fixture -> postJson("/internal/jobs/{runId}/progress", fixture.runId(), "{\"processedItems\":1,\"totalItems\":4}"))
            .expectedStatus(HttpStatus.NO_CONTENT)
            .expectedBody(content().string(""))
            .build();
    }

    private static RunApiTestCase filesWithoutUploadsTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("files-without-uploads"))
            .request(fixture -> get("/internal/job-runs/{runId}/files", fixture.runId()))
            .expectedStatus(HttpStatus.OK)
            .expectedBody(jsonPath("$.data").isEmpty())
            .build();
    }

    private static RunApiTestCase completeTestCase() {
        return RunApiTestCase.builder()
            .existingJob(job("complete"))
            .request(fixture -> postJson("/internal/job-runs/{runId}/complete", fixture.runId(), "{\"success\":true}"))
            .expectedStatus(HttpStatus.NO_CONTENT)
            .expectedBody(content().string(""))
            .build();
    }

    private static JobRequest job(String name) {
        return manualJob(name, JobType.COMPANY_LIST_UPDATE, List.of("GPW-" + name), JobParams.NONE);
    }

    private static RequestBuilder postJson(String path, long id, String body) {
        return post(path, id).contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
