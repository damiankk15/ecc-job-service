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
public record FinishTestCase(
    // input
    JobRun run,
    boolean success,
    Instant finishedAt,
    // expected results
    Outcome<RunState> expectedState
) {
    private static final String QUEUED_R = "Run null cannot finish from status QUEUED (expected RUNNING)";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("Queued run", queuedTestCase()),

                // positive test cases
                argumentSet("Running run that succeeded", succeededTestCase()),
                argumentSet("Running run that failed halfway", failedTestCase())
            );
        }
    }

    private static FinishTestCase queuedTestCase() {
        return FinishTestCase.builder()
            .run(Runs.queuedRun())
            .success(true)
            .finishedAt(FINISHED_AT_V)
            .expectedState(thrown(IllegalStateException.class, QUEUED_R))
            .build();
    }

    private static FinishTestCase succeededTestCase() {
        return FinishTestCase.builder()
            .run(Runs.runningRun())
            .success(true)
            .finishedAt(FINISHED_AT_V)
            .expectedState(returned(new RunState(RunStatus.SUCCEEDED, STARTED_AT_V, FINISHED_AT_V, 2, 2, 0, 0)))
            .build();
    }

    private static FinishTestCase failedTestCase() {
        JobRun run = Runs.runningRun();
        run.progress(1, null);

        return FinishTestCase.builder()
            .run(run)
            .success(false)
            .finishedAt(FINISHED_AT_V)
            .expectedState(returned(new RunState(RunStatus.FAILED, STARTED_AT_V, FINISHED_AT_V, 2, 1, 0, 0)))
            .build();
    }
}
