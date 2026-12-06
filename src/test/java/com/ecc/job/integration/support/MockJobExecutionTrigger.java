package com.ecc.job.integration.support;

import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.LogLevel;
import com.ecc.job.service.execution.DelegatingJobExecutionTrigger;
import com.ecc.job.service.execution.JobExecutionTrigger;
import com.ecc.job.service.execution.RunCompletedEvent;
import com.ecc.job.service.log.JobLogService;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Test-only stand-in for {@link DelegatingJobExecutionTrigger} and the per-job-type handlers it dispatches to. Simulates the round trip
 * (job-service triggers work, the other side eventually reports back with progress and a result) entirely in-process, with a fixed delay and a
 * couple of canned log lines, so the test suite doesn't depend on any real downstream service being reachable.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Service
@Profile("test")
public class MockJobExecutionTrigger implements JobExecutionTrigger {

    private final Set<Long> cancelledRunIds = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private final ApplicationEventPublisher events;
    private final JobLogService jobLogService;
    private final long delayMillis;

    /**
     * Creates a new trigger backed by the given event publisher and log service.
     *
     * @param events used to report completion via {@link RunCompletedEvent}
     * @param jobLogService used to record simulated progress lines while the run executes
     * @param delayMillis how long to simulate work for before reporting completion
     */
    public MockJobExecutionTrigger(
        ApplicationEventPublisher events,
        JobLogService jobLogService,
        @Value("${job.execution.mock-delay-ms:1000}") long delayMillis
    ) {
        this.events = events;
        this.jobLogService = jobLogService;
        this.delayMillis = delayMillis;
    }

    /**
     * {@inheritDoc}
     */
    @Async
    @Override
    public void trigger(JobRun run) {
        jobLogService.append(run.getId(), LogLevel.INFO, "Run started");

        sleep(delayMillis / 2);

        if (cancelledRunIds.remove(run.getId())) {
            jobLogService.append(run.getId(), LogLevel.INFO, "Run cancelled");

            return;
        }

        jobLogService.append(run.getId(), LogLevel.INFO, "Fetching data...");

        sleep(delayMillis / 2);

        if (cancelledRunIds.remove(run.getId())) {
            jobLogService.append(run.getId(), LogLevel.INFO, "Run cancelled");

            return;
        }

        jobLogService.append(run.getId(), LogLevel.INFO, "Run completed");

        events.publishEvent(new RunCompletedEvent(run.getId(), true));
    }

    /**
     * {@inheritDoc}
     *
     * <p>Marks the run so the in-flight {@link #trigger(JobRun)} simulation stops at its next checkpoint instead of reporting completion.
     */
    @Override
    public void cancel(JobRun run) {
        cancelledRunIds.add(run.getId());
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
