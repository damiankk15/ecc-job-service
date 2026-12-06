package com.ecc.job.repository;

import com.ecc.job.entity.JobLog;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

///////////////
/**
 * Spring Data repository for {@link JobLog}s.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public interface JobLogRepository extends JpaRepository<JobLog, Long> {
    /**
     * Fetches a page of log lines of the given run.
     *
     * @param runId the run id to match
     * @param pageable page number, size, and sort order
     * @return the matching page of log lines
     */
    Page<JobLog> findByRunId(Long runId, Pageable pageable);

    /**
     * Fetches every log line of the given run, oldest first. Used to replay the full backlog when a client subscribes to the live log stream.
     *
     * @param runId the run id to match
     * @return the matching log lines ordered by {@code id} ascending
     */
    List<JobLog> findByRunIdOrderByIdAsc(Long runId);

    /**
     * Deletes every log line of the given runs in a single statement. Must run inside a transaction.
     *
     * @param runIds the run ids to match
     */
    @Modifying
    @Query("delete from JobLog l where l.runId in :runIds")
    void deleteByRunIdIn(@Param("runIds") Collection<Long> runIds);
}
