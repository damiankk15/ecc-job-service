package com.ecc.job.service.execution.testcase;

import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.ecc.job.entity.JobType;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;

@Builder
public record ForTypeTestCase(
    // input
    JobType jobType,
    // expected results
    String expectedHandler
) {
    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                argumentSet("Job type with a handler", registeredTestCase()),
                argumentSet("Job type without a handler", notRegisteredTestCase())
            );
        }
    }

    private static ForTypeTestCase registeredTestCase() {
        return ForTypeTestCase.builder().jobType(JobType.COMPANY_LIST_UPDATE).expectedHandler("RecordingHandler:COMPANY_LIST_UPDATE").build();
    }

    private static ForTypeTestCase notRegisteredTestCase() {
        return ForTypeTestCase.builder().jobType(JobType.SCORING_RECALC).expectedHandler("NoWorkerExecutionHandler:SCORING_RECALC").build();
    }
}
