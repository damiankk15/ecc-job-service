package com.ecc.job.service.execution.handler;

import com.ecc.job.dto.TriggerJobRunRequest;
import com.ecc.job.model.Job;
import com.ecc.job.service.execution.JobCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.client.RestTemplate;

/**
 * Base class for {@link JobTypeExecutionHandler}s that start work by POSTing to a downstream microservice's job-type-specific endpoint. That call
 * only hands the work off — the target service responds immediately and reports progress and completion later via its own callbacks into
 * job-service ({@code POST /internal/jobs/{jobId}/logs} and {@code POST /internal/jobs/{jobId}/complete}), so this class doesn't publish a
 * completion event on success. It does publish a failed {@link JobCompletedEvent} itself if the handoff call fails outright, since the target
 * service will never learn about a job it was never told to run, and the job would otherwise stay {@link com.ecc.job.model.JobStatus#RUNNING}
 * forever.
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
     * @param cancelPath the target service's endpoint for cancelling an in-flight job, containing a {@code {jobId}} placeholder — shared across job
     *     types, since cancellation only needs the job id
     * @param events used to publish a failed {@link JobCompletedEvent} if the handoff call itself fails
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
    public void trigger(Job job) {
        try {
            restTemplate.postForEntity(url, new TriggerJobRunRequest(job.getId(), job.getScope()), Void.class);
        } catch (Exception e) {
            log.error("Failed to hand job {} off (job type {})", job.getId(), job.getJobType(), e);
            events.publishEvent(new JobCompletedEvent(job.getId(), false));
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>Best-effort: the target service may have already finished the job, may not honor cancellation for this job type, or may simply be
     * unreachable. Any of those are logged and swallowed rather than propagated — {@code job} is already {@link com.ecc.job.model.JobStatus#CANCELLED}
     * locally either way, and there's no local state left to roll back.
     */
    @Async
    @Override
    public void cancel(Job job) {
        try {
            restTemplate.postForEntity(cancelUrlTemplate, null, Void.class, job.getId());
        } catch (Exception e) {
            log.warn(
                "Failed to notify downstream service that job {} was cancelled (job type {}) — its execution may keep running",
                job.getId(),
                job.getJobType(),
                e
            );
        }
    }
}
