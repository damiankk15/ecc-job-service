package com.ecc.job.service.log;

import com.ecc.job.entity.JobLog;
import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.LogLevel;
import com.ecc.job.exception.ResourceNotFoundException;
import com.ecc.job.repository.JobLogRepository;
import com.ecc.job.repository.JobRunRepository;
import com.ecc.job.service.JobService;
import com.ecc.job.util.Instants;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default {@link JobLogService} implementation, backed by {@link JobLogRepository}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Service
public class JobLogServiceImpl implements JobLogService {

    private final JobRunRepository jobRunRepository;
    private final JobLogRepository jobLogRepository;
    private final ApplicationEventPublisher events;

    /**
     * Creates a new service backed by the given repositories and event publisher. Depends on {@link JobRunRepository} directly, rather than
     * {@link JobService}, because the active {@code JobExecutionTrigger} (reached from {@code JobServiceImpl} via {@code JobDispatchService}) may
     * itself depend on this service to record progress — as the test-only mock trigger does — so depending back on {@code JobService} here would
     * create a circular bean dependency in that case.
     *
     * @param jobRunRepository used to confirm a run exists and to count its warnings and errors
     * @param jobLogRepository the repository used to persist and query log lines
     * @param events used to publish {@link JobLogCreatedEvent} whenever a line is recorded
     */
    public JobLogServiceImpl(JobRunRepository jobRunRepository, JobLogRepository jobLogRepository, ApplicationEventPublisher events) {
        this.jobRunRepository = jobRunRepository;
        this.jobLogRepository = jobLogRepository;
        this.events = events;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public JobLog append(long runId, LogLevel level, String message) {
        JobRun run = jobRunRepository.findById(runId).orElseThrow(() -> ResourceNotFoundException.forRun(runId));
        run.count(level);

        JobLog saved = jobLogRepository.save(new JobLog(runId, Instants.now(), level, message));
        events.publishEvent(new JobLogCreatedEvent(saved));

        return saved;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public Page<JobLog> list(long runId, Pageable pageable) {
        if (!jobRunRepository.existsById(runId)) {
            throw ResourceNotFoundException.forRun(runId);
        }

        return jobLogRepository.findByRunId(runId, pageable);
    }
}
