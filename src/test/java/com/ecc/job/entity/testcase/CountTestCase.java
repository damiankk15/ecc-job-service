package com.ecc.job.entity.testcase;

import static com.ecc.job.entity.testcase.Runs.STARTED_AT_V;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.LogLevel;
import com.ecc.job.entity.RunStatus;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;

@Builder
public record CountTestCase(
    // input
    JobRun run,
    LogLevel level,
    // expected results
    RunState expectedState
) {
    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                argumentSet("Info line", infoTestCase()),
                argumentSet("Warning line", warningTestCase()),
                argumentSet("Error line", errorTestCase())
            );
        }
    }

    private static CountTestCase infoTestCase() {
        return CountTestCase.builder()
            .run(Runs.runningRun())
            .level(LogLevel.INFO)
            .expectedState(new RunState(RunStatus.RUNNING, STARTED_AT_V, null, 2, 0, 0, 0))
            .build();
    }

    private static CountTestCase warningTestCase() {
        return CountTestCase.builder()
            .run(Runs.runningRun())
            .level(LogLevel.WARN)
            .expectedState(new RunState(RunStatus.RUNNING, STARTED_AT_V, null, 2, 0, 1, 0))
            .build();
    }

    private static CountTestCase errorTestCase() {
        return CountTestCase.builder()
            .run(Runs.runningRun())
            .level(LogLevel.ERROR)
            .expectedState(new RunState(RunStatus.RUNNING, STARTED_AT_V, null, 2, 0, 0, 1))
            .build();
    }
}
