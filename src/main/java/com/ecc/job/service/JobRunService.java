package com.ecc.job.service;

import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobRunFile;
import com.ecc.job.exception.InvalidJobStateException;
import com.ecc.job.exception.ResourceNotFoundException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Manages the runs of the jobs: lists them, cancels them, and records what the services executing them report.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public interface JobRunService {
    /**
     * Lists the runs matching every filter criterion, of all jobs or of one.
     *
     * @param jobId the job whose runs to list, or {@code null} for the runs of all jobs
     * @param filters the parsed {@code filter} criteria
     * @param pageable page number, size, and sort order
     * @return the matching page of runs
     * @throws ResourceNotFoundException if {@code jobId} is given and no job with that id exists
     */
    Page<JobRun> list(Long jobId, List<FilterCriteria> filters, Pageable pageable);

    /**
     * Returns a run.
     *
     * @param runId the run id
     * @return the run
     * @throws ResourceNotFoundException if no run with that id exists
     */
    JobRun get(long runId);

    /**
     * Cancels an active run and starts the queued runs it was blocking.
     *
     * @param runId the run id
     * @return the cancelled run
     * @throws ResourceNotFoundException if no run with that id exists
     * @throws InvalidJobStateException if the run already finished
     */
    JobRun cancel(long runId);

    /**
     * Records that the service executing a run finished it.
     *
     * @param runId the run id
     * @param success whether the run succeeded
     * @throws ResourceNotFoundException if no run with that id exists
     */
    void complete(long runId, boolean success);

    /**
     * Records the progress reported by the service executing a run.
     *
     * @param runId the run id
     * @param processedItems how many items are done
     * @param totalItems how many items the run processes in all, or {@code null} to keep the current total
     * @return the run
     * @throws ResourceNotFoundException if no run with that id exists
     */
    JobRun progress(long runId, int processedItems, Integer totalItems);

    /**
     * Returns the files uploaded with the given runs.
     *
     * @param runIds the run ids
     * @return the files by run id, in upload order; a run without files is missing from the map
     */
    Map<Long, List<JobRunFile>> filesOf(Collection<Long> runIds);

    /**
     * Returns the latest run of each of the given jobs.
     *
     * @param jobIds the job ids
     * @return the latest run by job id; a job without runs is missing from the map
     */
    Map<Long, JobRun> latestOf(Collection<Long> jobIds);
}
