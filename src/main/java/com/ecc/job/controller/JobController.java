package com.ecc.job.controller;

import com.ecc.job.assembler.JobModelAssembler;
import com.ecc.job.dto.ApiResponse;
import com.ecc.job.dto.CreateJobRequest;
import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobStatus;
import com.ecc.job.exception.InvalidFilterException;
import com.ecc.job.exception.InvalidSortException;
import com.ecc.job.model.JobModel;
import com.ecc.job.service.JobService;
import com.ecc.job.web.FilterCriteriaParser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing create, read, delete and cancel operations for {@link Job}s, returned as HAL+JSON wrapped in {@link ApiResponse}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Tag(name = "Job API", description = "Create, list, cancel and delete jobs")
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;
    private final JobModelAssembler jobModelAssembler;
    private final PagedResourcesAssembler<Job> pagedResourcesAssembler;
    private final FilterCriteriaParser filterCriteriaParser;

    /**
     * Creates a new controller backed by the given service, HATEOAS assemblers and filter parser.
     *
     * @param jobService the service used to create, query, and mutate jobs
     * @param jobModelAssembler converts a {@link Job} to a {@link JobModel} with links
     * @param pagedResourcesAssembler converts a {@link Page} of jobs to a HATEOAS {@link PagedModel}
     * @param filterCriteriaParser parses {@code getJobs}'s {@code filter} parameter
     */
    public JobController(
        JobService jobService,
        JobModelAssembler jobModelAssembler,
        PagedResourcesAssembler<Job> pagedResourcesAssembler,
        FilterCriteriaParser filterCriteriaParser
    ) {
        this.jobService = jobService;
        this.jobModelAssembler = jobModelAssembler;
        this.pagedResourcesAssembler = pagedResourcesAssembler;
        this.filterCriteriaParser = filterCriteriaParser;
    }

    /**
     * Creates a new job, which starts immediately or queues until a conflicting job finishes.
     *
     * @param request the job type and scope
     * @return {@code 201 Created} with a {@code Location} header and the created job, or {@code 400 Bad Request} if the request body is invalid
     */
    @Operation(
        summary = "Creates a new job",
        description = "Creates a job of the given type for the given scope. The job starts immediately (RUNNING), or is QUEUED when an earlier job " +
            "of the same type with an overlapping scope is still active, and starts automatically once that job finishes.",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "201",
                description = "Created",
                content = {
                    @Content(
                        mediaType = MediaTypes.HAL_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class),
                        examples = {
                            @ExampleObject(
                                name = "Example response",
                                value = """
                                {
                                  "data": {
                                    "_links": {
                                      "self": { "href": "https://ecc-api.local/api/jobs/1" },
                                      "logs": { "href": "https://ecc-api.local/api/jobs/1/logs" },
                                      "logs-stream": { "href": "https://ecc-api.local/api/jobs/1/logs/stream" },
                                      "cancel": { "href": "https://ecc-api.local/api/jobs/1/cancel" }
                                    },
                                    "createdAt": "2026-11-21T10:00:00Z",
                                    "finishedAt": null,
                                    "id": 1,
                                    "jobStatus": "RUNNING",
                                    "jobType": "COMPANY_LIST_UPDATE",
                                    "scope": ["GPW"],
                                    "startedAt": "2026-11-21T10:00:00Z",
                                    "triggeredBy": "mock-user"
                                  },
                                  "errors": [],
                                  "status": "OK"
                                }
                                """
                            ),
                        }
                    ),
                }
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "400",
                description = "Bad Request",
                content = {
                    @Content(
                        mediaType = MediaTypes.HAL_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class),
                        examples = {
                            @ExampleObject(
                                name = "Example response",
                                value = """
                                {
                                  "errors": [{ "code": "VALIDATION_ERROR", "message": "must not be empty", "field": "scope" }],
                                  "status": "VALIDATION_ERROR"
                                }
                                """
                            ),
                        }
                    ),
                }
            ),
        }
    )
    @PostMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobModel>> createJob(@Valid @RequestBody CreateJobRequest request) {
        JobModel jobModel = jobModelAssembler.toModel(jobService.create(request));

        return ResponseEntity.created(URI.create(jobModel.getRequiredLink("self").getHref())).body(ApiResponse.ok(jobModel));
    }

    /**
     * Lists jobs matching every criterion in {@code filter}, paged and sorted according to {@code pageable}.
     *
     * @param filter a JSON array of {@link FilterCriteria}, or {@code null} to not filter at all
     * @param pageable page number, size, and sort order
     * @return {@code 200 OK} with the matching jobs as a HATEOAS page, or {@code 400 Bad Request} for an invalid sort or filter
     * @throws InvalidSortException if {@code pageable} sorts by a property that isn't sortable
     * @throws InvalidFilterException if {@code filter} isn't valid JSON, names a field that isn't filterable, pairs a field with an operator it
     *     doesn't support, or gives a value that doesn't match what the operator expects
     */
    @Operation(
        summary = "Lists jobs",
        description = "Returns a page of jobs. The optional filter parameter is a JSON array of criteria combined with AND, each with a field, an " +
            "operator and a value, e.g. [{\"field\":\"jobStatus\",\"operator\":\"isAnyOf\",\"value\":[\"RUNNING\",\"QUEUED\"]}]. Jobs can be " +
            "sorted by any field except scope.",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "200",
                description = "OK",
                content = {
                    @Content(
                        mediaType = MediaTypes.HAL_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class),
                        examples = {
                            @ExampleObject(
                                name = "Example response",
                                value = """
                                {
                                  "data": {
                                    "_embedded": {
                                      "items": [
                                        {
                                          "_links": {
                                            "self": { "href": "https://ecc-api.local/api/jobs/1" },
                                            "logs": { "href": "https://ecc-api.local/api/jobs/1/logs" },
                                            "logs-stream": { "href": "https://ecc-api.local/api/jobs/1/logs/stream" },
                                            "cancel": { "href": "https://ecc-api.local/api/jobs/1/cancel" }
                                          },
                                          "createdAt": "2026-11-21T10:00:00Z",
                                          "finishedAt": null,
                                          "id": 1,
                                          "jobStatus": "RUNNING",
                                          "jobType": "COMPANY_LIST_UPDATE",
                                          "scope": ["GPW"],
                                          "startedAt": "2026-11-21T10:00:00Z",
                                          "triggeredBy": "mock-user"
                                        }
                                      ]
                                    },
                                    "_links": { "self": { "href": "https://ecc-api.local/api/jobs?page=0&size=20" } },
                                    "page": { "number": 0, "size": 20, "totalElements": 1, "totalPages": 1 }
                                  },
                                  "errors": [],
                                  "status": "OK"
                                }
                                """
                            ),
                        }
                    ),
                }
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "400",
                description = "Bad Request",
                content = {
                    @Content(
                        mediaType = MediaTypes.HAL_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class),
                        examples = {
                            @ExampleObject(
                                name = "Invalid filter",
                                value = """
                                {
                                  "errors": [{ "code": "INVALID_REQUEST", "message": "Cannot filter by 'triggeredBy'" }],
                                  "status": "VALIDATION_ERROR"
                                }
                                """
                            ),
                            @ExampleObject(
                                name = "Invalid sort",
                                value = """
                                {
                                  "errors": [{ "code": "INVALID_REQUEST", "message": "Cannot sort by 'scope'" }],
                                  "status": "VALIDATION_ERROR"
                                }
                                """
                            ),
                        }
                    ),
                }
            ),
        }
    )
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<PagedModel<JobModel>>> getJobs(@RequestParam(required = false) String filter, Pageable pageable) {
        Page<Job> page = jobService.list(filterCriteriaParser.parse(filter), pageable);

        return ResponseEntity.ok(ApiResponse.ok(pagedResourcesAssembler.toModel(page, jobModelAssembler)));
    }

    /**
     * Fetches a single job by id.
     *
     * @param jobId the job id
     * @return {@code 200 OK} with the job, or {@code 404 Not Found} if it doesn't exist
     */
    @Operation(
        summary = "Returns a single job",
        description = "Returns the job with the given id, with links to its log history, its live log stream and, while it is still active, its " +
            "cancel action.",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "200",
                description = "OK",
                content = {
                    @Content(
                        mediaType = MediaTypes.HAL_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class),
                        examples = {
                            @ExampleObject(
                                name = "Example response",
                                value = """
                                {
                                  "data": {
                                    "_links": {
                                      "self": { "href": "https://ecc-api.local/api/jobs/1" },
                                      "logs": { "href": "https://ecc-api.local/api/jobs/1/logs" },
                                      "logs-stream": { "href": "https://ecc-api.local/api/jobs/1/logs/stream" }
                                    },
                                    "createdAt": "2026-11-21T10:00:00Z",
                                    "finishedAt": "2026-11-21T10:05:00Z",
                                    "id": 1,
                                    "jobStatus": "SUCCEEDED",
                                    "jobType": "COMPANY_LIST_UPDATE",
                                    "scope": ["GPW"],
                                    "startedAt": "2026-11-21T10:00:00Z",
                                    "triggeredBy": "mock-user"
                                  },
                                  "errors": [],
                                  "status": "OK"
                                }
                                """
                            ),
                        }
                    ),
                }
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "404",
                description = "Not Found",
                content = {
                    @Content(
                        mediaType = MediaTypes.HAL_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class),
                        examples = {
                            @ExampleObject(
                                name = "Example response",
                                value = """
                                {
                                  "errors": [{ "code": "NOT_FOUND", "message": "Job with id 1 not found" }],
                                  "status": "NOT_FOUND_ERROR"
                                }
                                """
                            ),
                        }
                    ),
                }
            ),
        }
    )
    @GetMapping(value = "/{jobId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobModel>> getJob(@PathVariable long jobId) {
        return ResponseEntity.ok(ApiResponse.ok(jobModelAssembler.toModel(jobService.get(jobId))));
    }

    /**
     * Cancels a running or queued job.
     *
     * @param jobId the job id
     * @return {@code 200 OK} with the cancelled job, {@code 404 Not Found} if it doesn't exist, or {@code 400 Bad Request} if it isn't currently
     *     {@link JobStatus#RUNNING} or {@link JobStatus#QUEUED}
     */
    @Operation(
        summary = "Cancels a job",
        description = "Cancels a RUNNING or QUEUED job. A running job's downstream execution is asked to stop on a best-effort basis; the job is " +
            "marked CANCELLED either way, and any job queued behind it may start.",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "200",
                description = "OK",
                content = {
                    @Content(
                        mediaType = MediaTypes.HAL_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class),
                        examples = {
                            @ExampleObject(
                                name = "Example response",
                                value = """
                                {
                                  "data": {
                                    "_links": {
                                      "self": { "href": "https://ecc-api.local/api/jobs/1" },
                                      "logs": { "href": "https://ecc-api.local/api/jobs/1/logs" },
                                      "logs-stream": { "href": "https://ecc-api.local/api/jobs/1/logs/stream" }
                                    },
                                    "createdAt": "2026-11-21T10:00:00Z",
                                    "finishedAt": "2026-11-21T10:02:00Z",
                                    "id": 1,
                                    "jobStatus": "CANCELLED",
                                    "jobType": "COMPANY_LIST_UPDATE",
                                    "scope": ["GPW"],
                                    "startedAt": "2026-11-21T10:00:00Z",
                                    "triggeredBy": "mock-user"
                                  },
                                  "errors": [],
                                  "status": "OK"
                                }
                                """
                            ),
                        }
                    ),
                }
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "400",
                description = "Bad Request",
                content = {
                    @Content(
                        mediaType = MediaTypes.HAL_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class),
                        examples = {
                            @ExampleObject(
                                name = "Example response",
                                value = """
                                {
                                  "errors": [{ "code": "INVALID_STATE", "message": "Job 1 cannot be cancelled — current status: SUCCEEDED" }],
                                  "status": "INVALID_STATE"
                                }
                                """
                            ),
                        }
                    ),
                }
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "404",
                description = "Not Found",
                content = {
                    @Content(
                        mediaType = MediaTypes.HAL_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class),
                        examples = {
                            @ExampleObject(
                                name = "Example response",
                                value = """
                                {
                                  "errors": [{ "code": "NOT_FOUND", "message": "Job with id 1 not found" }],
                                  "status": "NOT_FOUND_ERROR"
                                }
                                """
                            ),
                        }
                    ),
                }
            ),
        }
    )
    @PostMapping(value = "/{jobId}/cancel", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobModel>> cancelJob(@PathVariable long jobId) {
        return ResponseEntity.ok(ApiResponse.ok(jobModelAssembler.toModel(jobService.cancel(jobId))));
    }

    /**
     * Deletes a job and all of its log lines.
     *
     * @param jobId the job id
     * @return {@code 204 No Content}, or {@code 404 Not Found} if the job doesn't exist
     */
    @Operation(
        summary = "Deletes a job",
        description = "Deletes the job with the given id together with all of its log lines, and closes any open log stream for it.",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "No Content"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "404",
                description = "Not Found",
                content = {
                    @Content(
                        mediaType = MediaTypes.HAL_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class),
                        examples = {
                            @ExampleObject(
                                name = "Example response",
                                value = """
                                {
                                  "errors": [{ "code": "NOT_FOUND", "message": "Job with id 1 not found" }],
                                  "status": "NOT_FOUND_ERROR"
                                }
                                """
                            ),
                        }
                    ),
                }
            ),
        }
    )
    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> deleteJob(@PathVariable long jobId) {
        jobService.delete(jobId);

        return ResponseEntity.noContent().build();
    }
}
