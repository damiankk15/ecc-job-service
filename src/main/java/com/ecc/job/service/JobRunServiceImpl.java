package com.ecc.job.service;

import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobRunFile;
import com.ecc.job.entity.RunStatus;
import com.ecc.job.exception.InvalidJobStateException;
import com.ecc.job.exception.ResourceNotFoundException;
import com.ecc.job.repository.JobRepository;
import com.ecc.job.repository.JobRunFileRepository;
import com.ecc.job.repository.JobRunRepository;
import com.ecc.job.repository.JobSpecifications;
import com.ecc.job.service.execution.RunCompletedEvent;
import com.ecc.job.service.scope.ScopeFilterResolver;
import com.ecc.job.util.Instants;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default {@link JobRunService} implementation, backed by {@link JobRunRepository}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Service
public class JobRunServiceImpl implements JobRunService {

    private final JobRepository jobRepository;
    private final JobRunRepository jobRunRepository;
    private final JobRunFileRepository jobRunFileRepository;
    private final JobDispatchService jobDispatchService;
    private final ApplicationEventPublisher events;
    private final ScopeFilterResolver scopeFilterResolver;

    /**
     * Creates a new service.
     *
     * @param jobRepository used to confirm a job exists before listing its runs
     * @param jobRunRepository the repository used to persist and query runs
     * @param jobRunFileRepository used to read the files uploaded with runs
     * @param jobDispatchService stops a cancelled run and starts the queued runs it was blocking
     * @param events used to publish {@link RunTerminatedEvent} when a run is cancelled, and {@link RunCompletedEvent} when one finishes
     * @param scopeFilterResolver resolves fuzzy scope filter terms to market codes before querying
     */
    public JobRunServiceImpl(
        JobRepository jobRepository,
        JobRunRepository jobRunRepository,
        JobRunFileRepository jobRunFileRepository,
        JobDispatchService jobDispatchService,
        ApplicationEventPublisher events,
        ScopeFilterResolver scopeFilterResolver
    ) {
        this.jobRepository = jobRepository;
        this.jobRunRepository = jobRunRepository;
        this.jobRunFileRepository = jobRunFileRepository;
        this.jobDispatchService = jobDispatchService;
        this.events = events;
        this.scopeFilterResolver = scopeFilterResolver;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public Page<JobRun> list(Long jobId, List<FilterCriteria> filters, Pageable pageable) {
        JobSpecifications.RUNS.requireSortable(pageable.getSort());

        Specification<JobRun> specification = JobSpecifications.RUNS.filter(scopeFilterResolver.resolve(filters));

        if (jobId != null) {
            if (!jobRepository.existsById(jobId)) {
                throw ResourceNotFoundException.forJob(jobId);
            }

            specification = specification.and(JobSpecifications.runsOf(jobId));
        }

        return jobRunRepository.findAll(specification, pageable);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public JobRun get(long runId) {
        return jobRunRepository.findById(runId).orElseThrow(() -> ResourceNotFoundException.forRun(runId));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JobRun cancel(long runId) {
        JobRun run = get(runId);
        RunStatus previousStatus = run.getRunStatus();

        if (!previousStatus.isActive()) {
            throw new InvalidJobStateException("The run has already finished.");
        }

        run.cancel(Instants.now());
        JobRun cancelled = jobRunRepository.save(run);
        events.publishEvent(new RunTerminatedEvent(cancelled.getId()));

        if (previousStatus == RunStatus.RUNNING) {
            jobDispatchService.cancelExecution(cancelled);
        }

        jobDispatchService.dispatchQueuedRuns(cancelled.getJobType());

        return cancelled;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void complete(long runId, boolean success) {
        get(runId);
        events.publishEvent(new RunCompletedEvent(runId, success));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public JobRun progress(long runId, int processedItems, Integer totalItems) {
        JobRun run = get(runId);
        run.progress(processedItems, totalItems);

        return jobRunRepository.save(run);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public Map<Long, List<JobRunFile>> filesOf(Collection<Long> runIds) {
        if (runIds.isEmpty()) {
            return Map.of();
        }

        return jobRunFileRepository.findByRunIdInOrderByIdAsc(runIds).stream().collect(Collectors.groupingBy(JobRunFile::getRunId));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public Map<Long, JobRun> latestOf(Collection<Long> jobIds) {
        if (jobIds.isEmpty()) {
            return Map.of();
        }

        return jobRunRepository.findLatestOf(jobIds).stream().collect(Collectors.toMap(JobRun::getJobId, Function.identity()));
    }
}
