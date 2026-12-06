package com.ecc.job.repository;

import com.ecc.job.entity.JobRunFile;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data repository for the {@link JobRunFile}s uploaded with runs.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public interface JobRunFileRepository extends JpaRepository<JobRunFile, Long> {
    /**
     * Finds the files of a run.
     *
     * @param runId the run id
     * @return the files, in upload order
     */
    List<JobRunFile> findByRunIdOrderByIdAsc(Long runId);

    /**
     * Finds the files of several runs, for a page of a run list.
     *
     * @param runIds the run ids
     * @return the files, in upload order
     */
    List<JobRunFile> findByRunIdInOrderByIdAsc(Collection<Long> runIds);

    /**
     * Deletes the files of the given runs.
     *
     * @param runIds the run ids
     */
    @Modifying
    @Query("delete from JobRunFile f where f.runId in :runIds")
    void deleteByRunIdIn(@Param("runIds") Collection<Long> runIds);
}
