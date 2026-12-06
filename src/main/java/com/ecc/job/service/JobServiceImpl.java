package com.ecc.job.service;

import com.ecc.job.dto.FilterCriteria;
import com.ecc.job.dto.JobRequest;
import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobDefinition;
import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobRunFile;
import com.ecc.job.entity.RunStatus;
import com.ecc.job.entity.RunTrigger;
import com.ecc.job.exception.InvalidJobStateException;
import com.ecc.job.exception.ResourceNotFoundException;
import com.ecc.job.exception.ValidationException;
import com.ecc.job.repository.JobLogRepository;
import com.ecc.job.repository.JobRepository;
import com.ecc.job.repository.JobRunFileRepository;
import com.ecc.job.repository.JobRunRepository;
import com.ecc.job.repository.JobSpecifications;
import com.ecc.job.service.schedule.CronSchedule;
import com.ecc.job.service.scope.ScopeFilterResolver;
import com.ecc.job.service.stooq.CheckedUpload;
import com.ecc.job.service.stooq.StooqUploadChecker;
import com.ecc.job.service.stooq.UploadedFile;
import com.ecc.job.util.Instants;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Default {@link JobService} implementation, backed by {@link JobRepository}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Service
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;
    private final JobRunRepository jobRunRepository;
    private final JobRunFileRepository jobRunFileRepository;
    private final JobLogRepository jobLogRepository;
    private final JobDefinitionValidator validator;
    private final JobDispatchService jobDispatchService;
    private final ScopeFilterResolver scopeFilterResolver;
    private final TransactionTemplate transactionTemplate;

    /**
     * Creates a new service.
     *
     * @param jobRepository the repository used to persist and query jobs
     * @param jobRunRepository used to queue runs and to delete them with their job
     * @param jobRunFileRepository used to keep the files uploaded with a run and to delete them with their job
     * @param jobLogRepository used to delete the log lines of the runs of a deleted job
     * @param validator checks the rules of the job type
     * @param jobDispatchService decides whether a queued run starts immediately, and starts its execution
     * @param scopeFilterResolver resolves fuzzy scope filter terms to market codes before querying
     * @param transactionManager commits a queued run with its files before the run is dispatched
     */
    public JobServiceImpl(
        JobRepository jobRepository,
        JobRunRepository jobRunRepository,
        JobRunFileRepository jobRunFileRepository,
        JobLogRepository jobLogRepository,
        JobDefinitionValidator validator,
        JobDispatchService jobDispatchService,
        ScopeFilterResolver scopeFilterResolver,
        PlatformTransactionManager transactionManager
    ) {
        this.jobRepository = jobRepository;
        this.jobRunRepository = jobRunRepository;
        this.jobRunFileRepository = jobRunFileRepository;
        this.jobLogRepository = jobLogRepository;
        this.validator = validator;
        this.jobDispatchService = jobDispatchService;
        this.scopeFilterResolver = scopeFilterResolver;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public Page<Job> list(List<FilterCriteria> filters, String search, Pageable pageable) {
        JobSpecifications.JOBS.requireSortable(pageable.getSort());

        return jobRepository.findAll(
            JobSpecifications.JOBS.filter(scopeFilterResolver.resolve(filters)).and(JobSpecifications.nameContains(search)),
            pageable
        );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(readOnly = true)
    public Job get(long id) {
        return jobRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.forJob(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public Job create(JobRequest request) {
        Instant now = Instants.now();
        Job job = new Job(validator.validate(request), now, Actors.USER);
        scheduleNext(job, now);

        return jobRepository.save(job);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public Job update(long id, JobRequest request) {
        Job job = get(id);

        if (request.jobType() != job.getJobType()) {
            throw new ValidationException("jobType", "The job type cannot change.");
        }

        JobDefinition definition = validator.validate(request);
        Instant now = Instants.now();
        job.update(definition, now, Actors.USER);
        scheduleNext(job, now);

        return jobRepository.save(job);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public Job setActive(long id, boolean active) {
        Job job = get(id);
        Instant now = Instants.now();
        job.setActive(active, now, Actors.USER);
        scheduleNext(job, now);

        return jobRepository.save(job);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public void delete(long id) {
        Job job = get(id);

        if (jobRunRepository.existsByJobIdAndRunStatusIn(id, RunStatus.activeStatuses())) {
            throw new InvalidJobStateException("The job has a run in progress. Cancel it first.");
        }

        List<Long> runIds = jobRunRepository.findIdsByJobId(id);

        if (!runIds.isEmpty()) {
            jobLogRepository.deleteByRunIdIn(runIds);
            jobRunFileRepository.deleteByRunIdIn(runIds);
            jobRunRepository.deleteAll(jobRunRepository.findAllById(runIds));
        }

        jobRepository.delete(job);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JobRun runNow(long id, List<UploadedFile> files) {
        JobRun run = transactionTemplate.execute(status -> queue(id, files));
        jobDispatchService.tryDispatch(run);

        return run;
    }

    /**
     * Checks and persists a new manual run with its files.
     */
    private JobRun queue(long id, List<UploadedFile> files) {
        Job job = get(id);

        if (jobRunRepository.existsByJobIdAndRunStatusIn(id, RunStatus.activeStatuses())) {
            throw new InvalidJobStateException("\"" + job.getName() + "\" is already running.");
        }

        List<CheckedUpload> uploads = checkFiles(job, files);
        JobRun run = jobRunRepository.save(new JobRun(job, RunTrigger.MANUAL, Actors.USER, Instants.now()));

        for (CheckedUpload upload : uploads) {
            jobRunFileRepository.save(
                new JobRunFile(
                    run.getId(),
                    upload.file().symbol(),
                    upload.file().fileName(),
                    upload.stooqFile().from(),
                    upload.stooqFile().to(),
                    upload.stooqFile().sessions(),
                    upload.file().content()
                )
            );
        }

        return run;
    }

    private static List<CheckedUpload> checkFiles(Job job, List<UploadedFile> files) {
        if (job.getParams().isStooqFile()) {
            return StooqUploadChecker.check(files, job.getScope());
        }

        if (!files.isEmpty()) {
            throw new ValidationException(StooqUploadChecker.FIELD, "Only a stooq file backfill takes files.");
        }

        return List.of();
    }

    private static void scheduleNext(Job job, Instant now) {
        job.scheduleNext(job.isScheduled() ? CronSchedule.next(job.getCronExpression(), job.getTimeZone(), now) : null);
    }
}
