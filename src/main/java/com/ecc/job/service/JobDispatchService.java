package com.ecc.job.service;

import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.JobType;
import com.ecc.job.entity.RunStatus;
import com.ecc.job.repository.JobRunRepository;
import com.ecc.job.service.execution.JobExecutionTrigger;
import com.ecc.job.service.execution.RunCompletedEvent;
import com.ecc.job.util.Instants;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * Decides whether a run can start immediately or must queue behind a conflicting one, and drives it from {@link RunStatus#QUEUED} through
 * {@link RunStatus#RUNNING} to a terminal state. Two runs of the same {@link JobType} whose {@code scope} lists overlap never execute concurrently —
 * the later one queues until the earlier one finishes or is cancelled.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Service
public class JobDispatchService {

    private static final Logger log = LoggerFactory.getLogger(JobDispatchService.class);

    // Guards the check-then-dispatch sequence in tryDispatch/dispatchQueuedRuns so two concurrently-queued overlapping runs can't both see "not
    // blocked" at once. Single-JVM only — a multi-instance deployment would need DB-level locking instead.
    private final Object dispatchLock = new Object();

    private final JobRunRepository jobRunRepository;
    private final JobExecutionTrigger jobExecutionTrigger;
    private final ApplicationEventPublisher events;

    /**
     * Creates a new dispatch service.
     *
     * @param jobRunRepository the repository used to query and persist runs
     * @param jobExecutionTrigger starts the actual work behind a dispatched run
     * @param events used to publish {@link RunTerminatedEvent} when a run reaches a terminal status
     */
    public JobDispatchService(JobRunRepository jobRunRepository, JobExecutionTrigger jobExecutionTrigger, ApplicationEventPublisher events) {
        this.jobRunRepository = jobRunRepository;
        this.jobExecutionTrigger = jobExecutionTrigger;
        this.events = events;
    }

    /**
     * Dispatches {@code run} to {@link RunStatus#RUNNING} if nothing of the same {@link JobType} with an overlapping scope is already active;
     * otherwise leaves it {@link RunStatus#QUEUED}.
     *
     * @param run a newly-queued, already-persisted run
     */
    public void tryDispatch(JobRun run) {
        synchronized (dispatchLock) {
            if (!isBlocked(run)) {
                dispatch(run);
            }
        }
    }

    /**
     * Re-checks every {@link RunStatus#QUEUED} run of the given type, oldest first, and dispatches any that are no longer blocked. Called after a run
     * of that type finishes or a queued one is cancelled, since either can free up a conflicting run behind it.
     *
     * @param jobType the job type to re-scan
     */
    public void dispatchQueuedRuns(JobType jobType) {
        synchronized (dispatchLock) {
            List<JobRun> queued = jobRunRepository.findByJobTypeAndRunStatusInOrderByIdAsc(jobType, List.of(RunStatus.QUEUED));

            for (JobRun run : queued) {
                if (!isBlocked(run)) {
                    dispatch(run);
                }
            }
        }
    }

    /**
     * Best-effort request to stop the work behind an in-flight run, delegating to whatever {@link JobExecutionTrigger} started it.
     *
     * @param run a run just marked {@link RunStatus#CANCELLED}, previously {@link RunStatus#RUNNING}
     */
    public void cancelExecution(JobRun run) {
        jobExecutionTrigger.cancel(run);
    }

    /**
     * Records the outcome of a run and re-scans the queue for its job type. If the run was deleted (with its job) while its execution was still in
     * flight, this logs a warning and returns without failing. Likewise, if the run is no longer {@link RunStatus#RUNNING} (it was cancelled while
     * this completion was in flight from the downstream service), the event is ignored so a late success/failure can't clobber the cancellation —
     * {@code cancel} already re-scans the queue itself, so nothing is lost by skipping that here too.
     *
     * @param event the completion event published by a {@link JobExecutionTrigger}
     */
    @EventListener
    public void onRunCompleted(RunCompletedEvent event) {
        Optional<JobRun> maybeRun = jobRunRepository.findById(event.runId());

        if (maybeRun.isEmpty()) {
            log.warn("Run {} completed but no longer exists (likely deleted mid-execution)", event.runId());

            return;
        }

        JobRun run = maybeRun.get();

        if (run.getRunStatus() != RunStatus.RUNNING) {
            log.warn(
                "Run {} completed but is already {} (likely cancelled while its downstream execution was still in flight) — ignoring",
                event.runId(),
                run.getRunStatus()
            );

            return;
        }

        run.finish(event.success(), Instants.now());
        jobRunRepository.save(run);
        events.publishEvent(new RunTerminatedEvent(run.getId()));

        dispatchQueuedRuns(run.getJobType());
    }

    /**
     * Checks whether an earlier run of the same type and overlapping scope is still active. Only runs with a smaller id than {@code candidate} count
     * — {@code id} is a reliable, collision-free insertion-order signal.
     *
     * @param candidate the run to check
     * @return {@code true} if an earlier, active, scope-overlapping run of the same type exists
     */
    private boolean isBlocked(JobRun candidate) {
        List<JobRun> active = jobRunRepository.findByJobTypeAndRunStatusInOrderByIdAsc(candidate.getJobType(), RunStatus.activeStatuses());

        return active
            .stream()
            .filter(other -> other.getId() < candidate.getId())
            .anyMatch(other -> !Collections.disjoint(other.getScope(), candidate.getScope()));
    }

    /**
     * Marks {@code run} as {@link RunStatus#RUNNING}, persists it, and starts its execution. Callers are responsible for confirming it's not
     * {@link #isBlocked(JobRun) blocked} first.
     *
     * @param run the run to dispatch
     */
    private void dispatch(JobRun run) {
        run.start(Instants.now());
        jobRunRepository.save(run);

        jobExecutionTrigger.trigger(run);
    }
}
