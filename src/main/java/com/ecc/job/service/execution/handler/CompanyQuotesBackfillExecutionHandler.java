package com.ecc.job.service.execution.handler;

import com.ecc.job.entity.JobType;
import com.ecc.job.service.execution.RunCompletedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * Starts {@link JobType#COMPANY_QUOTES_BACKFILL} jobs by calling companies-service.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Service
@Profile("!test")
public class CompanyQuotesBackfillExecutionHandler extends AbstractRemoteJobTypeExecutionHandler {

    /**
     * Creates a new handler that calls companies-service at the given base URL and path.
     *
     * @param restTemplate the shared client to POST with
     * @param baseUrl companies-service's base URL
     * @param path companies-service's endpoint for starting a company quotes backfill run
     * @param cancelPath companies-service's endpoint for cancelling an in-flight run
     * @param events used to publish a failed {@link RunCompletedEvent} if the handoff call itself fails
     */
    public CompanyQuotesBackfillExecutionHandler(
        RestTemplate restTemplate,
        @Value("${company.service.base-url}") String baseUrl,
        @Value("${company.service.company-quotes-backfill-path}") String path,
        @Value("${company.service.job-cancel-path}") String cancelPath,
        ApplicationEventPublisher events
    ) {
        super(restTemplate, baseUrl, path, cancelPath, events);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JobType supports() {
        return JobType.COMPANY_QUOTES_BACKFILL;
    }
}
