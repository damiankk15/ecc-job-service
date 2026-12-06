package com.ecc.job.service;

import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.dto.JobRequest;
import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobRun;
import com.ecc.job.exception.InvalidJobStateException;
import com.ecc.job.exception.ResourceNotFoundException;
import com.ecc.job.exception.ValidationException;
import com.ecc.job.service.stooq.UploadedFile;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Manages the jobs: what to do and when, and starting their runs on demand.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public interface JobService {
    /**
     * Lists the jobs matching every filter criterion and the quick search.
     *
     * @param filters the parsed {@code filter} criteria
     * @param search the text of the quick search, matched against the name, or {@code null}
     * @param pageable page number, size, and sort order
     * @return the matching page of jobs
     */
    Page<Job> list(List<FilterCriteria> filters, String search, Pageable pageable);

    /**
     * Returns a job.
     *
     * @param id the job id
     * @return the job
     * @throws ResourceNotFoundException if no job with that id exists
     */
    Job get(long id);

    /**
     * Creates a job and schedules its first run when it runs by a schedule.
     *
     * @param request the settings of the job
     * @return the created job
     * @throws ValidationException if a rule of the job type is broken
     */
    Job create(JobRequest request);

    /**
     * Replaces the settings of a job; its type never changes. Runs already queued keep the settings they were queued with.
     *
     * @param id the job id
     * @param request the new settings
     * @return the changed job
     * @throws ResourceNotFoundException if no job with that id exists
     * @throws ValidationException if the request changes the job type or breaks a rule of the job type
     */
    Job update(long id, JobRequest request);

    /**
     * Turns the schedule of a job on or off.
     *
     * @param id the job id
     * @param active whether the schedule is on
     * @return the changed job
     * @throws ResourceNotFoundException if no job with that id exists
     */
    Job setActive(long id, boolean active);

    /**
     * Deletes a job with all its runs, their files and logs.
     *
     * @param id the job id
     * @throws ResourceNotFoundException if no job with that id exists
     * @throws InvalidJobStateException if the job has an active run
     */
    void delete(long id);

    /**
     * Queues a run of a job now, whatever its schedule.
     *
     * @param id the job id
     * @param files the files uploaded with the run: one per scope entry for a stooq file backfill, none for every other job
     * @return the queued (or already started) run
     * @throws ResourceNotFoundException if no job with that id exists
     * @throws InvalidJobStateException if the job has an active run
     * @throws ValidationException if the files do not fit the job
     */
    JobRun runNow(long id, List<UploadedFile> files);
}
