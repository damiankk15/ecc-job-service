package com.ecc.job.controller;

import com.ecc.job.assembler.JobRunModelAssembler;
import com.ecc.job.dto.ApiResponse;
import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.entity.JobRun;
import com.ecc.job.model.JobRunModel;
import com.ecc.job.service.JobRunService;
import com.ecc.job.web.FilterCriteriaParser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for the {@link JobRun}s of all jobs: list, read and cancel. Returned as HAL+JSON wrapped in {@link ApiResponse}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Tag(name = "Job Run API", description = "List, read and cancel the runs of the jobs")
@RestController
@RequestMapping("/api/job-runs")
public class JobRunController {

    private final JobRunService jobRunService;
    private final JobRunModelAssembler jobRunModelAssembler;
    private final PagedResourcesAssembler<JobRun> pagedResourcesAssembler;
    private final FilterCriteriaParser filterCriteriaParser;

    /**
     * Creates a new controller.
     *
     * @param jobRunService the service used to query and cancel runs
     * @param jobRunModelAssembler converts a {@link JobRun} to a {@link JobRunModel} with links
     * @param pagedResourcesAssembler converts a page of runs to a HATEOAS {@link PagedModel}
     * @param filterCriteriaParser parses the {@code filter} parameter
     */
    public JobRunController(
        JobRunService jobRunService,
        JobRunModelAssembler jobRunModelAssembler,
        PagedResourcesAssembler<JobRun> pagedResourcesAssembler,
        FilterCriteriaParser filterCriteriaParser
    ) {
        this.jobRunService = jobRunService;
        this.jobRunModelAssembler = jobRunModelAssembler;
        this.pagedResourcesAssembler = pagedResourcesAssembler;
        this.filterCriteriaParser = filterCriteriaParser;
    }

    /**
     * Lists the runs of all jobs matching every criterion in {@code filter}.
     *
     * @param filter a JSON array of {@link FilterCriteria}, or {@code null} to not filter at all
     * @param pageable page number, size, and sort order
     * @return {@code 200 OK} with the matching runs as a HATEOAS page
     */
    @Operation(
        summary = "Lists runs",
        description = "Returns a page of the runs of all jobs. Filterable: id, jobId, jobType, runStatus, trigger, triggeredBy, scope, queuedAt, " +
            "startedAt, finishedAt."
    )
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid filter or sort"),
    })
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<PagedModel<JobRunModel>>> getRuns(@RequestParam(required = false) String filter, Pageable pageable) {
        return ResponseEntity.ok(
            ApiResponse.ok(
                jobRunModelAssembler.toPagedModel(jobRunService.list(null, filterCriteriaParser.parse(filter), pageable), pagedResourcesAssembler)
            )
        );
    }

    /**
     * Fetches a run.
     *
     * @param runId the run id
     * @return {@code 200 OK} with the run, or {@code 404 Not Found} if it doesn't exist
     */
    @Operation(
        summary = "Returns a run",
        description = "Returns the run with its progress, warning and error counts, the files uploaded with it, and links to its job, its log " +
            "history, its live log stream and, while it is active, to cancel it."
    )
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not Found"),
    })
    @GetMapping(value = "/{runId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobRunModel>> getRun(@PathVariable long runId) {
        return ResponseEntity.ok(ApiResponse.ok(jobRunModelAssembler.toModel(jobRunService.get(runId))));
    }

    /**
     * Cancels an active run.
     *
     * @param runId the run id
     * @return {@code 200 OK} with the cancelled run
     */
    @Operation(
        summary = "Cancels a run",
        description = "Cancels a QUEUED or RUNNING run. The service executing a running run is told to stop; the queued runs it was blocking start."
    )
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not Found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The run already finished (INVALID_STATE)"),
    })
    @PostMapping(value = "/{runId}/cancel", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobRunModel>> cancelRun(@PathVariable long runId) {
        return ResponseEntity.ok(ApiResponse.ok(jobRunModelAssembler.toModel(jobRunService.cancel(runId))));
    }
}
