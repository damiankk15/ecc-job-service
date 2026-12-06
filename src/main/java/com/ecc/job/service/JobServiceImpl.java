package com.ecc.job.service;

import com.ecc.job.dto.CreateJobRequest;
import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobStatus;
import com.ecc.job.exception.InvalidJobStateException;
import com.ecc.job.exception.ResourceNotFoundException;
import com.ecc.job.repository.JobLogRepository;
import com.ecc.job.repository.JobRepository;
import com.ecc.job.repository.JobSpecifications;
import com.ecc.job.service.execution.JobCompletedEvent;
import com.ecc.job.service.scope.ScopeFilterResolver;
import com.ecc.job.util.Instants;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default {@link JobService} implementation, backed by {@link JobRepository}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Service
public class JobServiceImpl implements JobService {

    private static final String MOCK_TRIGGERED_BY = "mock-user";

    private final JobRepository jobRepository;
    private final JobLogRepository jobLogRepository;
    private final JobDispatchService jobDispatchService;
    private final ApplicationEventPublisher events;
    private final ScopeFilterResolver scopeFilterResolver;

    /**
     * Creates a new service backed by the given repository and dispatcher.
     *
     * @param jobRepository the repository used to persist and query jobs
     * @param jobLogRepository used to delete a job's log lines together with the job
     * @param jobDispatchService decides whether a job runs immediately or queues, and starts its execution
     * @param events used to publish {@link JobTerminatedEvent} when a job is cancelled or deleted, and {@link JobCompletedEvent} when one finishes
     * @param scopeFilterResolver resolves fuzzy scope filter terms to exchange/market codes before querying
     */
    public JobServiceImpl(
        JobRepository jobRepository,
        JobLogRepository jobLogRepository,
        JobDispatchService jobDispatchService,
        ApplicationEventPublisher events,
        ScopeFilterResolver scopeFilterResolver
    ) {
        this.jobRepository = jobRepository;
        this.jobLogRepository = jobLogRepository;
        this.jobDispatchService = jobDispatchService;
        this.events = events;
        this.scopeFilterResolver = scopeFilterResolver;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<Job> list(List<FilterCriteria> filters, Pageable pageable) {
        JobSpecifications.requireSortable(pageable.getSort());

        return jobRepository.findAll(JobSpecifications.filter(scopeFilterResolver.resolve(filters)), pageable);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Job get(long id) {
        return jobRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.forJob(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Job create(CreateJobRequest request) {
        Job job = new Job(request.jobType(), request.scope(), Instants.now(), MOCK_TRIGGERED_BY);
        Job saved = jobRepository.save(job);
        jobDispatchService.tryDispatch(saved);

        return saved;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Job cancel(long id) {
        Job job = get(id);
        JobStatus previousStatus = job.getJobStatus();

        if (!previousStatus.isActive()) {
            throw new InvalidJobStateException("Job " + id + " cannot be cancelled — current status: " + previousStatus);
        }

        job.cancel(Instants.now());
        Job cancelled = jobRepository.save(job);
        events.publishEvent(new JobTerminatedEvent(cancelled.getId()));

        if (previousStatus == JobStatus.RUNNING) {
            jobDispatchService.cancelExecution(cancelled);
        }

        jobDispatchService.dispatchQueuedJobs(cancelled.getJobType());

        return cancelled;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void complete(long id, boolean success) {
        get(id);
        events.publishEvent(new JobCompletedEvent(id, success));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void delete(long id) {
        Job job = get(id);
        jobLogRepository.deleteByJobId(job.getId());
        jobRepository.delete(job);
        events.publishEvent(new JobTerminatedEvent(job.getId()));
    }
}
