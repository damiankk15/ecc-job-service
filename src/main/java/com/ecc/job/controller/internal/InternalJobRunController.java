package com.ecc.job.controller.internal;

import com.ecc.job.assembler.JobLogModelAssembler;
import com.ecc.job.dto.ApiResponse;
import com.ecc.job.dto.AppendJobLogRequest;
import com.ecc.job.dto.JobCompletionRequest;
import com.ecc.job.dto.RunFileContent;
import com.ecc.job.dto.RunProgressRequest;
import com.ecc.job.model.JobLogModel;
import com.ecc.job.service.JobRunService;
import com.ecc.job.service.log.JobLogService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal, service-to-service endpoints through which the service executing a run reads its uploaded files and reports its log lines,
 * progress and completion. Also served
 * under the former {@code /internal/jobs/{id}} paths, where the id is the run id, so a downstream service built against them keeps working.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@RestController
@RequestMapping({ "/internal/job-runs/{runId}", "/internal/jobs/{runId}" })
public class InternalJobRunController {

    private final JobRunService jobRunService;
    private final JobLogService jobLogService;
    private final JobLogModelAssembler jobLogModelAssembler;

    /**
     * Creates a new controller.
     *
     * @param jobRunService used to record the progress and the outcome of a run
     * @param jobLogService used to persist a log line and notify any open log stream
     * @param jobLogModelAssembler converts the persisted line to a {@link JobLogModel}
     */
    public InternalJobRunController(JobRunService jobRunService, JobLogService jobLogService, JobLogModelAssembler jobLogModelAssembler) {
        this.jobRunService = jobRunService;
        this.jobLogService = jobLogService;
        this.jobLogModelAssembler = jobLogModelAssembler;
    }

    /**
     * Returns the stooq CSVs uploaded with a run, in upload order.
     *
     * @param runId the run id
     * @return {@code 200 OK} with the files; an empty list for a run without files
     */
    @GetMapping("/files")
    public ResponseEntity<ApiResponse<List<RunFileContent>>> files(@PathVariable long runId) {
        List<RunFileContent> files = jobRunService.filesOf(List.of(runId)).getOrDefault(runId, List.of()).stream().map(RunFileContent::of).toList();

        return ResponseEntity.ok(ApiResponse.ok(files));
    }

    /**
     * Records a new log line of a run.
     *
     * @param runId the run id
     * @param request the line's severity and text
     * @return {@code 201 Created} with the recorded line, or {@code 404 Not Found} if the run doesn't exist
     */
    @PostMapping(value = "/logs", produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<ApiResponse<JobLogModel>> appendLog(@PathVariable long runId, @Valid @RequestBody AppendJobLogRequest request) {
        JobLogModel jobLogModel = jobLogModelAssembler.toModel(jobLogService.append(runId, request.logLevel(), request.message()));

        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(jobLogModel));
    }

    /**
     * Records the progress of a run.
     *
     * @param runId the run id
     * @param request how many items are done, and optionally how many there are in all
     * @return {@code 204 No Content}, or {@code 404 Not Found} if the run doesn't exist
     */
    @PostMapping("/progress")
    public ResponseEntity<Void> reportProgress(@PathVariable long runId, @Valid @RequestBody RunProgressRequest request) {
        jobRunService.progress(runId, request.processedItems(), request.totalItems());

        return ResponseEntity.noContent().build();
    }

    /**
     * Records that a run finished. The outcome is applied before responding, so a {@code 204} means the run's status is already updated (or the
     * completion was ignored because the run is no longer running).
     *
     * @param runId the run id
     * @param request whether the run succeeded
     * @return {@code 204 No Content}, or {@code 404 Not Found} if the run doesn't exist
     */
    @PostMapping("/complete")
    public ResponseEntity<Void> completeRun(@PathVariable long runId, @Valid @RequestBody JobCompletionRequest request) {
        jobRunService.complete(runId, request.success());

        return ResponseEntity.noContent().build();
    }
}
