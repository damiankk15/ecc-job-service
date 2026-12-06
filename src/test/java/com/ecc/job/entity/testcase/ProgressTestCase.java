package com.ecc.job.entity.testcase;

import static com.ecc.job.entity.testcase.Runs.STARTED_AT_V;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.RunStatus;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;

@Builder
public record ProgressTestCase(
    // input
    JobRun run,
    int processedItems,
    Integer totalItems,
    // expected results
    RunState expectedState
) {
    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                argumentSet("Items done within the total", withinTotalTestCase()),
                argumentSet("New total reported", newTotalTestCase()),
                argumentSet("More items done than the total", beyondTotalTestCase())
            );
        }
    }

    private static ProgressTestCase withinTotalTestCase() {
        return ProgressTestCase.builder()
            .run(Runs.runningRun())
            .processedItems(1)
            .expectedState(new RunState(RunStatus.RUNNING, STARTED_AT_V, null, 2, 1, 0, 0))
            .build();
    }

    private static ProgressTestCase newTotalTestCase() {
        return ProgressTestCase.builder()
            .run(Runs.runningRun())
            .processedItems(120)
            .totalItems(480)
            .expectedState(new RunState(RunStatus.RUNNING, STARTED_AT_V, null, 480, 120, 0, 0))
            .build();
    }

    private static ProgressTestCase beyondTotalTestCase() {
        return ProgressTestCase.builder()
            .run(Runs.runningRun())
            .processedItems(5)
            .expectedState(new RunState(RunStatus.RUNNING, STARTED_AT_V, null, 2, 2, 0, 0))
            .build();
    }
}
