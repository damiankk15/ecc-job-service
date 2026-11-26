package com.ecc.job.controller;

import com.ecc.job.assembler.JobLogModelAssembler;
import com.ecc.job.dto.ApiResponse;
import com.ecc.job.entity.JobLog;
import com.ecc.job.exception.ResourceNotFoundException;
import com.ecc.job.model.JobLogModel;
import com.ecc.job.service.log.JobLogService;
import com.ecc.job.service.log.JobLogStreamRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * REST controller exposing a job's execution log, returned as HAL+JSON wrapped in {@link ApiResponse} and as a live event stream.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Tag(name = "Job Log API", description = "Read a job's execution log, paged or as a live stream")
@RestController
@RequestMapping("/api/jobs/{jobId}/logs")
public class JobLogController {

    private final JobLogService jobLogService;
    private final JobLogModelAssembler jobLogModelAssembler;
    private final PagedResourcesAssembler<JobLog> pagedResourcesAssembler;
    private final JobLogStreamRegistry jobLogStreamRegistry;

    /**
     * Creates a new controller backed by the given service, HATEOAS assemblers, and stream registry.
     *
     * @param jobLogService the service used to query a job's log lines
     * @param jobLogModelAssembler converts a {@link JobLog} to a {@link JobLogModel} with links
     * @param pagedResourcesAssembler converts a {@link Page} of log lines to a HATEOAS {@link PagedModel}
     * @param jobLogStreamRegistry opens live log streams for a job
     */
    public JobLogController(
        JobLogService jobLogService,
        JobLogModelAssembler jobLogModelAssembler,
        PagedResourcesAssembler<JobLog> pagedResourcesAssembler,
        JobLogStreamRegistry jobLogStreamRegistry
    ) {
        this.jobLogService = jobLogService;
        this.jobLogModelAssembler = jobLogModelAssembler;
        this.pagedResourcesAssembler = pagedResourcesAssembler;
        this.jobLogStreamRegistry = jobLogStreamRegistry;
    }

    /**
     * Lists a job's log lines, paged according to {@code pageable}. Lines come oldest first (by {@code id}) unless {@code pageable} asks for another
     * sort, so that consecutive pages never overlap or skip a line.
     *
     * @param jobId the job id
     * @param pageable page number, size, and sort order; defaults to sorting by {@code id} ascending
     * @return {@code 200 OK} with the job's log lines as a HATEOAS page, {@code 404 Not Found} if the job doesn't exist, or {@code 400 Bad Request}
     *     if {@code pageable} sorts by a property a log line doesn't have
     */
    @Operation(
        summary = "Lists a job's log lines",
        description = "Returns a page of the job's log lines, oldest first unless another sort is requested. Follow the page's next link to load " +
            "the rest of the log.",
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
                                        { "createdAt": "2026-11-21T10:00:00Z", "id": 1, "level": "INFO", "message": "Job started" },
                                        { "createdAt": "2026-11-21T10:00:05Z", "id": 2, "level": "INFO", "message": "Fetching data..." }
                                      ]
                                    },
                                    "_links": {
                                      "first": { "href": "https://ecc-api.local/api/jobs/1/logs?page=0&size=2&sort=id,asc" },
                                      "self": { "href": "https://ecc-api.local/api/jobs/1/logs?page=0&size=2&sort=id,asc" },
                                      "next": { "href": "https://ecc-api.local/api/jobs/1/logs?page=1&size=2&sort=id,asc" },
                                      "last": { "href": "https://ecc-api.local/api/jobs/1/logs?page=1&size=2&sort=id,asc" }
                                    },
                                    "page": { "number": 0, "size": 2, "totalElements": 3, "totalPages": 2 }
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
                                  "errors": [{ "code": "INVALID_REQUEST", "message": "Cannot sort by 'severity'" }],
                                  "status": "VALIDATION_ERROR"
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
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<PagedModel<JobLogModel>>> getJobLogs(
        @PathVariable long jobId,
        @PageableDefault(sort = "id") Pageable pageable
    ) {
        Page<JobLog> page = jobLogService.list(jobId, pageable);

        return ResponseEntity.ok(ApiResponse.ok(pagedResourcesAssembler.toModel(page, jobLogModelAssembler)));
    }

    /**
     * Opens a live stream of a job's log lines: replays every line recorded so far, then delivers new ones as they're recorded until the job
     * finishes. An unknown job gets a bodiless {@code 404} rather than going through the exception handler, whose JSON error body can't be written
     * to a client that only accepts {@code text/event-stream} (and that an {@code EventSource} couldn't read anyway).
     *
     * @param jobId the job id
     * @return {@code 200 OK} with an {@code SseEmitter} streaming {@code log} events (each carrying a {@link JobLogModel}) followed by a final
     *     {@code complete} event, or a bodiless {@code 404 Not Found} if the job doesn't exist
     */
    @Operation(
        summary = "Streams a job's log lines live",
        description = "Opens a server-sent event stream. Every line recorded so far is replayed first as a 'log' event, then new lines are sent as " +
            "they're recorded. A 'complete' event is sent and the stream closes when the job finishes (immediately, if it already has). A " +
            "keepalive comment is sent every 15 seconds while no lines arrive.",
        responses = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                responseCode = "200",
                description = "OK",
                content = {
                    @Content(
                        mediaType = MediaType.TEXT_EVENT_STREAM_VALUE,
                        examples = {
                            @ExampleObject(
                                name = "Example stream",
                                value = """
                                event:log
                                data:{"createdAt":"2026-11-21T10:00:00Z","id":1,"level":"INFO","message":"Job started"}

                                :keepalive

                                event:log
                                data:{"createdAt":"2026-11-21T10:00:20Z","id":2,"level":"INFO","message":"Job completed"}

                                event:complete
                                """
                            ),
                        }
                    ),
                }
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not Found (no body)"),
        }
    )
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> streamJobLogs(@PathVariable long jobId) {
        try {
            return ResponseEntity.ok(jobLogStreamRegistry.subscribe(jobId));
        } catch (ResourceNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
