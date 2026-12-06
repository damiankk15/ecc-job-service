package com.ecc.job.service.execution.testcase;

import static com.ecc.job.support.Outcome.returned;
import static com.ecc.job.support.Outcome.thrown;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.ecc.job.entity.JobType;
import com.ecc.job.service.execution.handler.JobTypeExecutionHandler;
import com.ecc.job.support.Outcome;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;

@Builder
public record JobTypeExecutionHandlerFactoryTestCase(
    // input
    List<JobTypeExecutionHandler> handlers,
    // expected results
    Outcome<Map<JobType, String>> expectedHandlers
) {
    private static final String DUPLICATE_R =
        "Multiple JobTypeExecutionHandler beans support COMPANY_LIST_UPDATE: RecordingHandler and RecordingHandler";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("Two handlers of one job type", duplicateTestCase()),

                // positive test cases
                argumentSet("Handlers of the company-service job types", companyServiceHandlersTestCase()),
                argumentSet("No handlers", noHandlersTestCase())
            );
        }
    }

    private static JobTypeExecutionHandlerFactoryTestCase duplicateTestCase() {
        return JobTypeExecutionHandlerFactoryTestCase.builder()
            .handlers(List.of(new RecordingHandler(JobType.COMPANY_LIST_UPDATE), new RecordingHandler(JobType.COMPANY_LIST_UPDATE)))
            .expectedHandlers(thrown(IllegalStateException.class, DUPLICATE_R))
            .build();
    }

    private static JobTypeExecutionHandlerFactoryTestCase companyServiceHandlersTestCase() {
        Map<JobType, String> handlers = noWorkerHandlers();
        handlers.put(JobType.COMPANY_LIST_UPDATE, "RecordingHandler:COMPANY_LIST_UPDATE");
        handlers.put(JobType.COMPANY_DETAILS_UPDATE, "RecordingHandler:COMPANY_DETAILS_UPDATE");

        return JobTypeExecutionHandlerFactoryTestCase.builder()
            .handlers(List.of(new RecordingHandler(JobType.COMPANY_DETAILS_UPDATE), new RecordingHandler(JobType.COMPANY_LIST_UPDATE)))
            .expectedHandlers(returned(handlers))
            .build();
    }

    private static JobTypeExecutionHandlerFactoryTestCase noHandlersTestCase() {
        return JobTypeExecutionHandlerFactoryTestCase.builder().handlers(List.of()).expectedHandlers(returned(noWorkerHandlers())).build();
    }

    private static Map<JobType, String> noWorkerHandlers() {
        Map<JobType, String> handlers = new LinkedHashMap<>();

        for (JobType jobType : JobType.values()) {
            handlers.put(jobType, "NoWorkerExecutionHandler:" + jobType);
        }

        return handlers;
    }
}
