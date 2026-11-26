package com.ecc.job.controller.internal;

import com.ecc.job.dto.JobCompletionRequest;
import com.ecc.job.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal, service-to-service endpoint for reporting that a job finished.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@RestController
@RequestMapping("/internal/jobs")
public class InternalJobController {

    private final JobService jobService;

    /**
     * Creates a new controller backed by the given service.
     *
     * @param jobService used to record the job's outcome
     */
    public InternalJobController(JobService jobService) {
        this.jobService = jobService;
    }

    /**
     * Records that a job finished. The outcome is applied before responding, so a {@code 204} means the job's status is already updated (or the
     * completion was ignored because the job is no longer running).
     *
     * @param jobId the job id
     * @param request whether the job succeeded
     * @return {@code 204 No Content}, or {@code 404 Not Found} if the job doesn't exist
     */
    @PostMapping("/{jobId}/complete")
    public ResponseEntity<Void> completeJob(@PathVariable long jobId, @Valid @RequestBody JobCompletionRequest request) {
        jobService.complete(jobId, request.success());

        return ResponseEntity.noContent().build();
    }
}
