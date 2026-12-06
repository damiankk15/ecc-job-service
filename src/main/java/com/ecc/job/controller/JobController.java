package com.ecc.job.controller;

import com.ecc.job.assembler.JobModelAssembler;
import com.ecc.job.assembler.JobRunModelAssembler;
import com.ecc.job.dto.ApiResponse;
import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.dto.JobActiveRequest;
import com.ecc.job.dto.JobRequest;
import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobRun;
import com.ecc.job.exception.InvalidFilterException;
import com.ecc.job.exception.InvalidSortException;
import com.ecc.job.exception.ValidationException;
import com.ecc.job.model.JobModel;
import com.ecc.job.model.JobRunModel;
import com.ecc.job.service.JobRunService;
import com.ecc.job.service.JobService;
import com.ecc.job.service.stooq.StooqUploadChecker;
import com.ecc.job.service.stooq.UploadedFile;
import com.ecc.job.web.FilterCriteriaParser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST controller for {@link Job}s: create, list, read, replace, pause or resume, delete, list their runs and run them now. Returned as HAL+JSON
 * wrapped in {@link ApiResponse}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Tag(name = "Job API", description = "Create, list, change and delete jobs, list their runs and run them now")
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;
    private final JobRunService jobRunService;
    private final JobModelAssembler jobModelAssembler;
    private final JobRunModelAssembler jobRunModelAssembler;
    private final PagedResourcesAssembler<Job> pagedJobsAssembler;
    private final PagedResourcesAssembler<JobRun> pagedRunsAssembler;
    private final FilterCriteriaParser filterCriteriaParser;

    /**
     * Creates a new controller.
     *
     * @param jobService the service used to create, query and change jobs
     * @param jobRunService the service used to list the runs of a job
     * @param jobModelAssembler converts a {@link Job} to a {@link JobModel} with links
     * @param jobRunModelAssembler converts a {@link JobRun} to a {@link JobRunModel} with links
     * @param pagedJobsAssembler converts a page of jobs to a HATEOAS {@link PagedModel}
     * @param pagedRunsAssembler converts a page of runs to a HATEOAS {@link PagedModel}
     * @param filterCriteriaParser parses the {@code filter} parameter of the lists
     */
    public JobController(
        JobService jobService,
        JobRunService jobRunService,
        JobModelAssembler jobModelAssembler,
        JobRunModelAssembler jobRunModelAssembler,
        PagedResourcesAssembler<Job> pagedJobsAssembler,
        PagedResourcesAssembler<JobRun> pagedRunsAssembler,
        FilterCriteriaParser filterCriteriaParser
    ) {
        this.jobService = jobService;
        this.jobRunService = jobRunService;
        this.jobModelAssembler = jobModelAssembler;
        this.jobRunModelAssembler = jobRunModelAssembler;
        this.pagedJobsAssembler = pagedJobsAssembler;
        this.pagedRunsAssembler = pagedRunsAssembler;
        this.filterCriteriaParser = filterCriteriaParser;
    }

    /**
     * Creates a job.
     *
     * @param request the settings of the job
     * @return {@code 201 Created} with a {@code Location} header and the created job
     * @throws ValidationException if a rule of the job type is broken
     */
    @Operation(
        summary = "Creates a job",
        description = "Creates a job of the given type, scope and parameters. A CRON job runs by its 5-field schedule read in its time zone while " +
            "it is active; a MANUAL job runs on demand only. A stooq file backfill is always MANUAL, since every run needs its own files."
    )
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Created"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid job (VALIDATION_ERROR naming the field)"),
    })
    @PostMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobModel>> createJob(@Valid @RequestBody JobRequest request) {
        JobModel jobModel = jobModelAssembler.toModel(jobService.create(request));

        return ResponseEntity.created(URI.create(jobModel.getRequiredLink("self").getHref())).body(ApiResponse.ok(jobModel));
    }

    /**
     * Lists the jobs matching every criterion in {@code filter} and the quick search {@code q}, paged and sorted according to {@code pageable}.
     *
     * @param filter a JSON array of {@link FilterCriteria}, or {@code null} to not filter at all
     * @param q the text of the quick search, matched against the name, or {@code null}
     * @param pageable page number, size, and sort order
     * @return {@code 200 OK} with the matching jobs as a HATEOAS page
     * @throws InvalidFilterException if {@code filter} is not valid
     * @throws InvalidSortException if {@code pageable} sorts by a field that is not sortable
     */
    @Operation(
        summary = "Lists jobs",
        description = "Returns a page of jobs, each with the summary of its latest run. The optional filter parameter is a JSON array of criteria " +
            "combined with AND, each with a field, an operator and a value, e.g. [{\"field\":\"active\",\"operator\":\"is\",\"value\":true}]. " +
            "Filterable: id, name, jobType, scope, triggerMode, cronExpression, active, nextRunAt, createdAt, createdBy. The q parameter " +
            "searches the name."
    )
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid filter or sort"),
    })
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<PagedModel<JobModel>>> getJobs(
        @RequestParam(required = false) String filter,
        @RequestParam(required = false) String q,
        Pageable pageable
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok(jobModelAssembler.toPagedModel(jobService.list(filterCriteriaParser.parse(filter), q, pageable), pagedJobsAssembler))
        );
    }

    /**
     * Fetches a job.
     *
     * @param jobId the job id
     * @return {@code 200 OK} with the job, or {@code 404 Not Found} if it doesn't exist
     */
    @Operation(summary = "Returns a job", description = "Returns the job with the summary of its latest run and links to its runs and to run it now.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not Found"),
    })
    @GetMapping(value = "/{jobId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobModel>> getJob(@PathVariable long jobId) {
        return ResponseEntity.ok(ApiResponse.ok(jobModelAssembler.toModel(jobService.get(jobId))));
    }

    /**
     * Replaces the settings of a job.
     *
     * @param jobId the job id
     * @param request the new settings, of the same job type
     * @return {@code 200 OK} with the changed job
     */
    @Operation(
        summary = "Replaces a job",
        description = "Replaces the name, scope, parameters and schedule of a job. The job type cannot change. Runs already queued keep the " +
            "settings they were queued with."
    )
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid job (VALIDATION_ERROR naming the field)"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not Found"),
    })
    @PutMapping(value = "/{jobId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobModel>> updateJob(@PathVariable long jobId, @Valid @RequestBody JobRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(jobModelAssembler.toModel(jobService.update(jobId, request))));
    }

    /**
     * Pauses or resumes the schedule of a job.
     *
     * @param jobId the job id
     * @param request whether the schedule is on
     * @return {@code 200 OK} with the changed job
     */
    @Operation(summary = "Pauses or resumes a job", description = "Turns the schedule of a job on or off. A paused job still runs on demand.")
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not Found"),
    })
    @PatchMapping(value = "/{jobId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobModel>> setJobActive(@PathVariable long jobId, @Valid @RequestBody JobActiveRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(jobModelAssembler.toModel(jobService.setActive(jobId, request.active()))));
    }

    /**
     * Deletes a job with all its runs and their logs.
     *
     * @param jobId the job id
     * @return {@code 204 No Content}
     */
    @Operation(
        summary = "Deletes a job",
        description = "Deletes the job with all its runs, their files and logs. A job with an active run cannot be deleted."
    )
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "No Content"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not Found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The job has an active run (INVALID_STATE)"),
    })
    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> deleteJob(@PathVariable long jobId) {
        jobService.delete(jobId);

        return ResponseEntity.noContent().build();
    }

    /**
     * Lists the runs of a job.
     *
     * @param jobId the job id
     * @param filter a JSON array of {@link FilterCriteria}, or {@code null} to not filter at all
     * @param pageable page number, size, and sort order
     * @return {@code 200 OK} with the matching runs as a HATEOAS page
     */
    @Operation(
        summary = "Lists the runs of a job",
        description = "Returns a page of the runs of a job. Filterable: id, runStatus, trigger, triggeredBy, scope, queuedAt, startedAt, finishedAt."
    )
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OK"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid filter or sort"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not Found"),
    })
    @GetMapping(value = "/{jobId}/runs", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<PagedModel<JobRunModel>>> getJobRuns(
        @PathVariable long jobId,
        @RequestParam(required = false) String filter,
        Pageable pageable
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok(
                jobRunModelAssembler.toPagedModel(jobRunService.list(jobId, filterCriteriaParser.parse(filter), pageable), pagedRunsAssembler)
            )
        );
    }

    /**
     * Queues a run of a job now.
     *
     * @param jobId the job id
     * @return {@code 201 Created} with a {@code Location} header and the run
     */
    @Operation(
        summary = "Runs a job now",
        description = "Queues a MANUAL run of the job, whatever its schedule. The run starts at once, or waits QUEUED while an earlier run of the " +
            "same type with an overlapping scope is active. A stooq file backfill needs its files: send them as multipart/form-data instead."
    )
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Created"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
            responseCode = "400",
            description = "The job needs files (VALIDATION_ERROR, field file)"
        ),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not Found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The job has an active run (INVALID_STATE)"),
    })
    @PostMapping(value = "/{jobId}/run-now", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobRunModel>> runNow(@PathVariable long jobId) {
        return created(jobService.runNow(jobId, List.of()));
    }

    /**
     * Queues a run of a stooq file backfill now, with its files.
     *
     * @param jobId the job id
     * @param files the daily CSVs exported from stooq.pl, one per scope entry
     * @param symbols the scope entry of each file, in the same order
     * @return {@code 201 Created} with a {@code Location} header and the run
     * @throws IOException if a file cannot be read
     */
    @Operation(
        summary = "Runs a stooq file backfill now",
        description = "Queues a MANUAL run of a stooq file backfill with its files: a 'file' part (a daily CSV exported from stooq.pl) and a " +
            "'symbol' part (the company or market it is for) per scope entry of the job, in the same order."
    )
    @ApiResponses({
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Created"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid files (VALIDATION_ERROR, field file)"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not Found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The job has an active run (INVALID_STATE)"),
    })
    @PostMapping(value = "/{jobId}/run-now", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobRunModel>> runNowWithFiles(
        @PathVariable long jobId,
        @RequestParam(name = "file", required = false) List<MultipartFile> files,
        @RequestParam(name = "symbol", required = false) List<String> symbols
    ) throws IOException {
        List<MultipartFile> parts = files != null ? files : List.of();
        List<String> keys = symbols != null ? symbols : List.of();

        if (parts.size() != keys.size()) {
            throw new ValidationException(StooqUploadChecker.FIELD, "Every file needs the company or market it is for.");
        }

        List<UploadedFile> uploads = new ArrayList<>();

        for (int i = 0; i < parts.size(); i++) {
            MultipartFile part = parts.get(i);
            String fileName = part.getOriginalFilename() != null ? part.getOriginalFilename() : "upload.csv";
            uploads.add(new UploadedFile(keys.get(i).trim().toUpperCase(Locale.ROOT), fileName, new String(part.getBytes(), StandardCharsets.UTF_8)));
        }

        return created(jobService.runNow(jobId, uploads));
    }

    private ResponseEntity<ApiResponse<JobRunModel>> created(JobRun run) {
        // re-read: a run of a job type without a worker has already failed
        JobRunModel model = jobRunModelAssembler.toModel(jobRunService.get(run.getId()));

        return ResponseEntity.created(URI.create(model.getRequiredLink("self").getHref())).body(ApiResponse.ok(model));
    }
}
