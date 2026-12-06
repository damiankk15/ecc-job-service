package com.ecc.job.service.execution.handler;

import com.ecc.job.dto.TriggerJobRequest;
import com.ecc.job.entity.JobRun;
import com.ecc.job.service.execution.RunCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.client.RestTemplate;

/**
 * Base class for {@link JobTypeExecutionHandler}s that start work by POSTing to a downstream microservice's job-type-specific endpoint. That call
 * only hands the work off — the target service responds immediately and reports progress and completion later via its own callbacks into
 * job-service ({@code POST /internal/job-runs/{runId}/logs}, {@code /progress} and {@code /complete}), so this class doesn't publish a
 * completion event on success. It does publish a failed {@link RunCompletedEvent} itself if the handoff call fails outright, since the target
 * service will never learn about a run it was never told to execute, and the run would otherwise stay
 * {@link com.ecc.job.entity.RunStatus#RUNNING} forever.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public abstract class AbstractRemoteJobTypeExecutionHandler implements JobTypeExecutionHandler {

    private static final Logger log = LoggerFactory.getLogger(AbstractRemoteJobTypeExecutionHandler.class);

    private final RestTemplate restTemplate;
    private final String url;
    private final String cancelUrlTemplate;
    private final ApplicationEventPublisher events;

    /**
     * Creates a new handler that POSTs to {@code path} on the given base URL, using the given, centrally-configured {@link RestTemplate}.
     *
     * @param restTemplate the shared client to POST with
     * @param baseUrl the target service's base URL
     * @param path this job type's endpoint on that service — specific to the job type this handler {@link #supports()}, not shared with other
     *     handlers even when they target the same service
     * @param cancelPath the target service's endpoint for cancelling an in-flight run, containing a {@code {jobId}} placeholder (the run id) —
     *     shared across job types, since cancellation only needs the run id
     * @param events used to publish a failed {@link RunCompletedEvent} if the handoff call itself fails
     */
    protected AbstractRemoteJobTypeExecutionHandler(
        RestTemplate restTemplate,
        String baseUrl,
        String path,
        String cancelPath,
        ApplicationEventPublisher events
    ) {
        this.restTemplate = restTemplate;
        this.url = baseUrl + path;
        this.cancelUrlTemplate = baseUrl + cancelPath;
        this.events = events;
    }

    /**
     * {@inheritDoc}
     */
    @Async
    @Override
    public void trigger(JobRun run) {
        try {
            restTemplate.postForEntity(url, TriggerJobRequest.of(run.getId(), run.getScope(), run.getParams()), Void.class);
        } catch (Exception e) {
            log.error("Failed to hand run {} off (job type {})", run.getId(), run.getJobType(), e);
            events.publishEvent(new RunCompletedEvent(run.getId(), false));
        }
    }

    /**
     * {@inheritDoc}
     */
    @Async
    @Override
    public void cancel(JobRun run) {
        try {
            restTemplate.postForEntity(cancelUrlTemplate, null, Void.class, run.getId());
        } catch (Exception e) {
            log.warn(
                "Failed to notify downstream service that run {} was cancelled (job type {}) — its execution may keep running",
                run.getId(),
                run.getJobType(),
                e
            );
        }
    }
}
