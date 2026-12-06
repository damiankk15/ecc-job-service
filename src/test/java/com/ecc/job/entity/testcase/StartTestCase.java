package com.ecc.job.entity.testcase;

import static com.ecc.job.entity.testcase.Runs.STARTED_AT_V;
import static com.ecc.job.support.Outcome.returned;
import static com.ecc.job.support.Outcome.thrown;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.ecc.job.entity.JobRun;
import com.ecc.job.entity.RunStatus;
import com.ecc.job.support.Outcome;
import java.time.Instant;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;

@Builder
public record StartTestCase(
    // input
    JobRun run,
    Instant startedAt,
    // expected results
    Outcome<RunState> expectedState
) {
    private static final String RUNNING_R = "Run null cannot start from status RUNNING (expected QUEUED)";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("Running run", runningTestCase()),

                // positive test cases
                argumentSet("Queued run", queuedTestCase())
            );
        }
    }

    private static StartTestCase runningTestCase() {
        return StartTestCase.builder()
            .run(Runs.runningRun())
            .startedAt(STARTED_AT_V)
            .expectedState(thrown(IllegalStateException.class, RUNNING_R))
            .build();
    }

    private static StartTestCase queuedTestCase() {
        return StartTestCase.builder()
            .run(Runs.queuedRun())
            .startedAt(STARTED_AT_V)
            .expectedState(returned(new RunState(RunStatus.RUNNING, STARTED_AT_V, null, 2, 0, 0, 0)))
            .build();
    }
}
