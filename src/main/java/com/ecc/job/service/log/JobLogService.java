package com.ecc.job.service.log;

import com.ecc.job.entity.JobLog;
import com.ecc.job.entity.LogLevel;
import com.ecc.job.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Records and retrieves {@link JobLog} lines for a job's execution.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public interface JobLogService {
    /**
     * Records a new log line of a run, counts a warning or an error in the run, and publishes a {@link JobLogCreatedEvent} so any open log stream
     * of the run is notified. A message longer than {@link JobLog#MESSAGE_MAX_LENGTH} is truncated to fit rather than rejected, so an oversized
     * line (e.g. one carrying a stack trace) is still kept.
     *
     * @param runId the id of the run this line belongs to
     * @param level the line's severity
     * @param message the line's text
     * @return the persisted log line
     * @throws ResourceNotFoundException if no run with that id exists
     */
    JobLog append(long runId, LogLevel level, String message);

    /**
     * Lists the log lines of a run, paged according to {@code pageable}.
     *
     * @param runId the run id
     * @param pageable page number, size, and sort order
     * @return the matching page of log lines
     * @throws ResourceNotFoundException if no run with that id exists
     */
    Page<JobLog> list(long runId, Pageable pageable);
}
