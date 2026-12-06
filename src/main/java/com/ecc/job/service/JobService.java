package com.ecc.job.service;

import com.ecc.job.dto.CreateJobRequest;
import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobStatus;
import com.ecc.job.exception.InvalidFilterException;
import com.ecc.job.exception.InvalidJobStateException;
import com.ecc.job.exception.InvalidSortException;
import com.ecc.job.exception.ResourceNotFoundException;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Creates, queries, and mutates {@link Job}s.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public interface JobService {
    /**
     * Lists jobs matching every given filter criterion, paged and sorted according to {@code pageable}.
     *
     * @param filters the filter conditions to apply; an empty list means "don't filter at all"
     * @param pageable page number, size, and sort order
     * @return the matching jobs
     * @throws InvalidSortException if {@code pageable} sorts by a property that isn't sortable
     * @throws InvalidFilterException if any criterion names a field that isn't filterable, pairs a field with an operator it doesn't support, or
     *     gives a value that doesn't match what the operator expects
     */
    Page<Job> list(List<FilterCriteria> filters, Pageable pageable);

    /**
     * Fetches a single job by id.
     *
     * @param id the job id
     * @return the job
     * @throws ResourceNotFoundException if no job with that id exists
     */
    Job get(long id);

    /**
     * Creates a new job and dispatches it to {@link JobStatus#RUNNING} immediately, unless another job of the same type with an overlapping scope is
     * already active — in that case it's created {@link JobStatus#QUEUED} and dispatched automatically once that conflict clears.
     *
     * @param request the job type and scope
     * @return the created job, either {@link JobStatus#RUNNING} or {@link JobStatus#QUEUED}
     */
    Job create(CreateJobRequest request);

    /**
     * Cancels a running or queued job.
     *
     * @param id the job id
     * @return the cancelled job
     * @throws ResourceNotFoundException if no job with that id exists
     * @throws InvalidJobStateException if the job isn't currently {@link JobStatus#RUNNING} or {@link JobStatus#QUEUED}
     */
    Job cancel(long id);

    /**
     * Records that the downstream service executing a job finished it, moving the job to {@link JobStatus#SUCCEEDED} or {@link JobStatus#FAILED}
     * and re-scanning the queue for its job type. A completion for a job that's no longer {@link JobStatus#RUNNING} (e.g. cancelled meanwhile) is
     * ignored.
     *
     * @param id the job id
     * @param success whether the job succeeded
     * @throws ResourceNotFoundException if no job with that id exists
     */
    void complete(long id, boolean success);

    /**
     * Deletes a job together with all of its log lines.
     *
     * @param id the job id
     * @throws ResourceNotFoundException if no job with that id exists
     */
    void delete(long id);
}
