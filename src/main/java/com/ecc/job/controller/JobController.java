package com.ecc.job.controller;

import com.ecc.job.assembler.JobModelAssembler;
import com.ecc.job.dto.ApiResponse;
import com.ecc.job.dto.CreateJobRequest;
import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.exception.InvalidFilterException;
import com.ecc.job.exception.InvalidSortException;
import com.ecc.job.model.Job;
import com.ecc.job.model.JobModel;
import com.ecc.job.model.JobStatus;
import com.ecc.job.service.JobService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * REST controller exposing CRUD and lifecycle operations for {@link Job}s, returned as HAL+JSON wrapped in {@link ApiResponse}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@RestController
@RequestMapping("/api/jobs")
public class JobController {

    // Every Job field except scope — a one-to-many collection, which sorting can't meaningfully order by and which would silently corrupt
    // pagination (a multi-value job's row fans out across a join, so a page can end up missing jobs or reporting a wrong totalElements).
    private static final Set<String> SORTABLE_PROPERTIES = Set.of(
        "id",
        "jobType",
        "createdAt",
        "startedAt",
        "finishedAt",
        "jobStatus",
        "triggeredBy"
    );

    private final JobService jobService;
    private final JobModelAssembler jobModelAssembler;
    private final PagedResourcesAssembler<Job> pagedResourcesAssembler;
    private final ObjectMapper objectMapper;

    /**
     * Creates a new controller backed by the given service and HATEOAS assemblers.
     *
     * @param jobService the service used to create, query, and mutate jobs
     * @param jobModelAssembler converts a {@link Job} to a {@link JobModel} with links
     * @param pagedResourcesAssembler converts a {@link Page} of jobs to a HATEOAS {@link PagedModel}
     * @param objectMapper used to parse {@code getJobs}'s {@code filter} parameter
     */
    public JobController(
        JobService jobService,
        JobModelAssembler jobModelAssembler,
        PagedResourcesAssembler<Job> pagedResourcesAssembler,
        ObjectMapper objectMapper
    ) {
        this.jobService = jobService;
        this.jobModelAssembler = jobModelAssembler;
        this.pagedResourcesAssembler = pagedResourcesAssembler;
        this.objectMapper = objectMapper;
    }

    /**
     * Creates and immediately starts a new job.
     *
     * @param request the job type and scope
     * @return {@code 201 Created} with a {@code Location} header and the created job
     */
    @PostMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobModel>> createJob(@Valid @RequestBody CreateJobRequest request) {
        JobModel jobModel = jobModelAssembler.toModel(jobService.create(request));

        return ResponseEntity.created(URI.create(jobModel.getRequiredLink("self").getHref())).body(ApiResponse.success(jobModel));
    }

    /**
     * Lists jobs matching every criterion in {@code filter}, paged and sorted according to {@code pageable}.
     *
     * @param filter a JSON array of {@link FilterCriteria}, or {@code null} to not filter at all
     * @param pageable page number, size, and sort order
     * @return {@code 200 OK} with the matching jobs as a HATEOAS page
     * @throws InvalidSortException if {@code pageable} sorts by a property other than one of {@link #SORTABLE_PROPERTIES}
     * @throws InvalidFilterException if {@code filter} isn't valid JSON, names a field that isn't filterable, pairs a field with an operator it
     *     doesn't support, or gives a value that doesn't match what the operator expects
     */
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<PagedModel<JobModel>>> getJobs(@RequestParam(required = false) String filter, Pageable pageable) {
        validateSort(pageable.getSort());

        Page<Job> page = jobService.list(parseFilter(filter), pageable);

        return ResponseEntity.ok(ApiResponse.success(pagedResourcesAssembler.toModel(page, jobModelAssembler)));
    }

    /**
     * Rejects a sort on any property other than one of {@link #SORTABLE_PROPERTIES}.
     *
     * @param sort the requested sort order
     * @throws InvalidSortException if {@code sort} references a property outside {@link #SORTABLE_PROPERTIES}
     */
    private void validateSort(Sort sort) {
        for (Sort.Order order : sort) {
            if (!SORTABLE_PROPERTIES.contains(order.getProperty())) {
                throw new InvalidSortException("Cannot sort by '" + order.getProperty() + "'");
            }
        }
    }

    /**
     * Parses {@code getJobs}'s {@code filter} parameter into a list of criteria.
     *
     * @param filter a JSON array of {@link FilterCriteria}, or {@code null}/blank for no filtering
     * @return the parsed criteria, or an empty list if {@code filter} is {@code null}/blank
     * @throws InvalidFilterException if {@code filter} isn't valid JSON matching the expected shape
     */
    private List<FilterCriteria> parseFilter(String filter) {
        if (filter == null || filter.isBlank()) {
            return List.of();
        }

        try {
            return List.of(objectMapper.readValue(filter, FilterCriteria[].class));
        } catch (JacksonException e) {
            throw new InvalidFilterException("Malformed 'filter' parameter: " + e.getMessage());
        }
    }

    /**
     * Fetches a single job by id.
     *
     * @param jobId the job id
     * @return {@code 200 OK} with the job, or {@code 404 Not Found} if it doesn't exist
     */
    @GetMapping(value = "/{jobId}", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobModel>> getJob(@PathVariable long jobId) {
        return ResponseEntity.ok(ApiResponse.success(jobModelAssembler.toModel(jobService.get(jobId))));
    }

    /**
     * Cancels a running or queued job.
     *
     * @param jobId the job id
     * @return {@code 200 OK} with the cancelled job, or {@code 400 Bad Request} if the job isn't currently {@link JobStatus#RUNNING} or
     *     {@link JobStatus#QUEUED}
     */
    @PostMapping(value = "/{jobId}/cancel", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobModel>> cancelJob(@PathVariable long jobId) {
        return ResponseEntity.ok(ApiResponse.success(jobModelAssembler.toModel(jobService.cancel(jobId))));
    }

    /**
     * Deletes a job.
     *
     * @param jobId the job id
     * @return {@code 204 No Content}, or {@code 404 Not Found} if the job doesn't exist
     */
    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> deleteJob(@PathVariable long jobId) {
        jobService.delete(jobId);

        return ResponseEntity.noContent().build();
    }
}
