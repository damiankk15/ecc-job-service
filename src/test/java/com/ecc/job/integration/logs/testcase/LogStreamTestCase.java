package com.ecc.job.integration.logs.testcase;

import static com.ecc.job.integration.support.AbstractJobServiceIntegrationTest.manualJob;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.ecc.job.dto.JobRequest;
import com.ecc.job.entity.JobParams;
import com.ecc.job.entity.JobType;
import com.ecc.job.integration.support.Fixture;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.RequestBuilder;

@Builder
public record LogStreamTestCase(
    // input
    JobRequest existingJob,
    Function<Fixture, RequestBuilder> request,
    // expected results
    HttpStatus expectedStatus,
    boolean expectedOpen,
    boolean expectedHeartbeat
) {
    private static final String STREAM_PATH_V = "/api/job-runs/{runId}/logs/stream";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("Stream of an unknown run", unknownRunTestCase()),

                // positive test cases
                argumentSet("Stream of a running run", runningRunTestCase())
            );
        }
    }

    private static LogStreamTestCase unknownRunTestCase() {
        return LogStreamTestCase.builder()
            .existingJob(job("stream-unknown"))
            .request(fixture -> get(STREAM_PATH_V, Long.MAX_VALUE))
            .expectedStatus(HttpStatus.NOT_FOUND)
            .build();
    }

    private static LogStreamTestCase runningRunTestCase() {
        return LogStreamTestCase.builder()
            .existingJob(job("stream-running"))
            .request(fixture -> get(STREAM_PATH_V, fixture.runId()))
            .expectedStatus(HttpStatus.OK)
            .expectedOpen(true)
            .expectedHeartbeat(true)
            .build();
    }

    private static JobRequest job(String name) {
        return manualJob(name, JobType.COMPANY_LIST_UPDATE, List.of("GPW-" + name), JobParams.NONE);
    }
}
