package com.ecc.job.service.execution;

import com.ecc.job.entity.JobType;
import com.ecc.job.service.execution.handler.JobTypeExecutionHandler;
import com.ecc.job.service.execution.handler.NoWorkerExecutionHandler;
import com.ecc.job.service.log.JobLogService;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Resolves the {@link JobTypeExecutionHandler} that handles a given {@link JobType}, built once at startup from every registered handler bean. Adding
 * support for a new job type — even one handled by an entirely different downstream service or protocol — is just adding a new
 * {@link JobTypeExecutionHandler} bean; this class never needs to change. A job type without a handler bean gets a
 * {@link NoWorkerExecutionHandler}, which fails its runs with an error log.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Component
@Profile("!test")
public class JobTypeExecutionHandlerFactory {

    private static final Logger log = LoggerFactory.getLogger(JobTypeExecutionHandlerFactory.class);

    private final Map<JobType, JobTypeExecutionHandler> handlersByType;

    /**
     * Creates a new factory backed by every {@link JobTypeExecutionHandler} bean Spring finds.
     *
     * @param handlers every registered job-type handler
     * @param jobLogService records the error log of a run of a job type without a handler
     * @param events used to fail a run of a job type without a handler
     * @throws IllegalStateException if more than one handler claims the same type — checked here, rather than left to the first run of that type, so
     *     a misconfiguration breaks application startup
     */
    public JobTypeExecutionHandlerFactory(List<JobTypeExecutionHandler> handlers, JobLogService jobLogService, ApplicationEventPublisher events) {
        Map<JobType, JobTypeExecutionHandler> byType = new EnumMap<>(JobType.class);

        for (JobTypeExecutionHandler handler : handlers) {
            JobTypeExecutionHandler existing = byType.put(handler.supports(), handler);

            if (existing != null) {
                throw new IllegalStateException(
                    "Multiple JobTypeExecutionHandler beans support " +
                        handler.supports() +
                        ": " +
                        existing.getClass().getSimpleName() +
                        " and " +
                        handler.getClass().getSimpleName()
                );
            }
        }

        for (JobType jobType : JobType.values()) {
            if (!byType.containsKey(jobType)) {
                log.info("No worker for job type {}: its runs fail", jobType);
                byType.put(jobType, new NoWorkerExecutionHandler(jobType, jobLogService, events));
            }
        }

        this.handlersByType = byType;
    }

    /**
     * Returns the handler for the given job type.
     *
     * @param jobType the job type to resolve a handler for
     * @return the handler that {@link JobTypeExecutionHandler#supports() supports} {@code jobType}
     */
    public JobTypeExecutionHandler forType(JobType jobType) {
        return handlersByType.get(jobType);
    }
}
