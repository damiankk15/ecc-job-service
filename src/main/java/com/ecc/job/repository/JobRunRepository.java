package com.ecc.job.repository;

import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobType;
import com.ecc.job.entity.RunStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data repository for {@link JobRun}s.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public interface JobRunRepository extends JpaRepository<JobRun, Long>, JpaSpecificationExecutor<JobRun> {
    /**
     * Finds the runs of a job type in the given statuses, oldest first.
     *
     * @param jobType the job type
     * @param runStatuses the statuses
     * @return the matching runs, by ascending id
     */
    List<JobRun> findByJobTypeAndRunStatusInOrderByIdAsc(JobType jobType, Collection<RunStatus> runStatuses);

    /**
     * Tells whether a job has a run in one of the given statuses.
     *
     * @param jobId the job id
     * @param runStatuses the statuses
     * @return {@code true} if such a run exists
     */
    boolean existsByJobIdAndRunStatusIn(Long jobId, Collection<RunStatus> runStatuses);

    /**
     * Finds the latest run of a job.
     *
     * @param jobId the job id
     * @return the run with the highest id, if the job has any
     */
    Optional<JobRun> findFirstByJobIdOrderByIdDesc(Long jobId);

    /**
     * Finds the latest run of each of the given jobs, for a page of the job list.
     *
     * @param jobIds the job ids
     * @return the latest run of every job that has one
     */
    @Query("select r from JobRun r where r.id in (select max(r2.id) from JobRun r2 where r2.jobId in :jobIds group by r2.jobId)")
    List<JobRun> findLatestOf(@Param("jobIds") Collection<Long> jobIds);

    /**
     * Finds the ids of all runs of a job.
     *
     * @param jobId the job id
     * @return the run ids
     */
    @Query("select r.id from JobRun r where r.jobId = :jobId")
    List<Long> findIdsByJobId(@Param("jobId") Long jobId);
}
