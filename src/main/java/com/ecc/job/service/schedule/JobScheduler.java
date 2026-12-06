package com.ecc.job.service.schedule;

import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.RunStatus;
import com.ecc.job.entity.RunTrigger;
import com.ecc.job.entity.TriggerMode;
import com.ecc.job.repository.JobRepository;
import com.ecc.job.repository.JobRunRepository;
import com.ecc.job.service.Actors;
import com.ecc.job.service.JobDispatchService;
import com.ecc.job.util.Instants;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Queues a {@link RunTrigger#SCHEDULED} run of every active cron job whose next run is due, then moves the job's {@code nextRunAt} to the next
 * occurrence of its schedule. A job that still has an active run skips that occurrence, so a slow run never piles up runs behind it. Turned off
 * with {@code job.scheduler.enabled=false}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Component
@ConditionalOnProperty(name = "job.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class JobScheduler {

    private static final Logger log = LoggerFactory.getLogger(JobScheduler.class);

    private final JobRepository jobRepository;
    private final JobRunRepository jobRunRepository;
    private final JobDispatchService jobDispatchService;
    private final TransactionTemplate transactionTemplate;

    /**
     * Creates the scheduler.
     *
     * @param jobRepository used to find the due jobs and move their next run
     * @param jobRunRepository used to queue the runs
     * @param jobDispatchService starts a queued run when nothing blocks it
     * @param transactionManager commits each queued run before it is dispatched
     */
    public JobScheduler(
        JobRepository jobRepository,
        JobRunRepository jobRunRepository,
        JobDispatchService jobDispatchService,
        PlatformTransactionManager transactionManager
    ) {
        this.jobRepository = jobRepository;
        this.jobRunRepository = jobRunRepository;
        this.jobDispatchService = jobDispatchService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /**
     * Queues the runs of the due jobs; runs at the start of every minute, the finest step of a 5-field cron expression.
     */
    @Scheduled(cron = "${job.scheduler.cron:0 * * * * *}")
    public void runDueJobs() {
        Instant now = Instants.now();

        for (Job job : jobRepository.findByActiveTrueAndTriggerModeAndNextRunAtLessThanEqualOrderByNextRunAtAsc(TriggerMode.CRON, now)) {
            try {
                JobRun run = transactionTemplate.execute(status -> queue(job.getId(), now));

                if (run != null) {
                    jobDispatchService.tryDispatch(run);
                }
            } catch (RuntimeException e) {
                log.error("Failed to queue the scheduled run of job {}", job.getId(), e);
            }
        }
    }

    /**
     * Queues a run of a due job unless it has an active one, and moves its next run.
     *
     * @return the queued run, or {@code null} when the occurrence was skipped
     */
    private JobRun queue(long jobId, Instant now) {
        Job job = jobRepository.findById(jobId).orElse(null);

        if (job == null || !job.isScheduled()) {
            return null;
        }

        job.scheduleNext(CronSchedule.next(job.getCronExpression(), job.getTimeZone(), now));
        jobRepository.save(job);

        if (jobRunRepository.existsByJobIdAndRunStatusIn(jobId, RunStatus.activeStatuses())) {
            log.info("Job {} still has an active run, skipping its scheduled run", jobId);

            return null;
        }

        return jobRunRepository.save(new JobRun(job, RunTrigger.SCHEDULED, Actors.SCHEDULER, now));
    }
}
