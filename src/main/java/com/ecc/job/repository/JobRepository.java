package com.ecc.job.repository;

import com.ecc.job.entity.Job;
import com.ecc.job.entity.TriggerMode;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Spring Data repository for {@link Job}s.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public interface JobRepository extends JpaRepository<Job, Long>, JpaSpecificationExecutor<Job> {
    /**
     * Finds the scheduled jobs whose next run is due.
     *
     * @param triggerMode {@link TriggerMode#CRON}
     * @param now the current instant
     * @return the active jobs of the trigger mode whose {@code nextRunAt} is at or before {@code now}, oldest first
     */
    List<Job> findByActiveTrueAndTriggerModeAndNextRunAtLessThanEqualOrderByNextRunAtAsc(TriggerMode triggerMode, Instant now);
}
