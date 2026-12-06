package com.ecc.job.entity.testcase;

import static com.ecc.job.entity.testcase.Runs.FINISHED_AT_V;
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
public record CancelTestCase(
    // input
    JobRun run,
    Instant finishedAt,
    // expected results
    Outcome<RunState> expectedState
) {
    private static final Instant CANCELLED_AT_V = Instant.parse("2026-12-04T16:40:00Z");
    private static final String SUCCEEDED_R = "Run null cannot be cancelled from status SUCCEEDED";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("Finished run", finishedTestCase()),

                // positive test cases
                argumentSet("Queued run", queuedTestCase()),
                argumentSet("Running run", runningTestCase())
            );
        }
    }

    private static CancelTestCase finishedTestCase() {
        return CancelTestCase.builder()
            .run(Runs.succeededRun())
            .finishedAt(CANCELLED_AT_V)
            .expectedState(thrown(IllegalStateException.class, SUCCEEDED_R))
            .build();
    }

    private static CancelTestCase queuedTestCase() {
        return CancelTestCase.builder()
            .run(Runs.queuedRun())
            .finishedAt(CANCELLED_AT_V)
            .expectedState(returned(new RunState(RunStatus.CANCELLED, null, CANCELLED_AT_V, 2, 0, 0, 0)))
            .build();
    }

    private static CancelTestCase runningTestCase() {
        return CancelTestCase.builder()
            .run(Runs.runningRun())
            .finishedAt(FINISHED_AT_V)
            .expectedState(returned(new RunState(RunStatus.CANCELLED, STARTED_AT_V, FINISHED_AT_V, 2, 0, 0, 0)))
            .build();
    }
}
