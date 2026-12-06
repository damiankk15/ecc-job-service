package com.ecc.job.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ecc.job.entity.testcase.CancelTestCase;
import com.ecc.job.entity.testcase.CountTestCase;
import com.ecc.job.entity.testcase.FinishTestCase;
import com.ecc.job.entity.testcase.ProgressTestCase;
import com.ecc.job.entity.testcase.RunState;
import com.ecc.job.entity.testcase.StartTestCase;
import com.ecc.job.support.Outcome;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;

class JobRunTest {

    @DisplayName("[start] -> Should move a queued run to running, or reject a run that is not queued")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(StartTestCase.ArgumentsProvider.class)
    void shouldStartRun(StartTestCase testCase) {
        // given
        JobRun run = testCase.run();

        // when
        Outcome<RunState> state = Outcome.of(() -> {
            run.start(testCase.startedAt());

            return RunState.of(run);
        });

        // then
        assertEquals(testCase.expectedState(), state);
    }

    @DisplayName("[finish] -> Should move a running run to succeeded with every item done or to failed, or reject a run that is not running")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(FinishTestCase.ArgumentsProvider.class)
    void shouldFinishRun(FinishTestCase testCase) {
        // given
        JobRun run = testCase.run();

        // when
        Outcome<RunState> state = Outcome.of(() -> {
            run.finish(testCase.success(), testCase.finishedAt());

            return RunState.of(run);
        });

        // then
        assertEquals(testCase.expectedState(), state);
    }

    @DisplayName("[cancel] -> Should cancel a queued or running run, or reject a finished one")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(CancelTestCase.ArgumentsProvider.class)
    void shouldCancelRun(CancelTestCase testCase) {
        // given
        JobRun run = testCase.run();

        // when
        Outcome<RunState> state = Outcome.of(() -> {
            run.cancel(testCase.finishedAt());

            return RunState.of(run);
        });

        // then
        assertEquals(testCase.expectedState(), state);
    }

    @DisplayName("[progress] -> Should record the items done, capped at the total, and a new total when one is reported")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(ProgressTestCase.ArgumentsProvider.class)
    void shouldRecordProgress(ProgressTestCase testCase) {
        // given
        JobRun run = testCase.run();

        // when
        run.progress(testCase.processedItems(), testCase.totalItems());

        // then
        assertEquals(testCase.expectedState(), RunState.of(run));
    }

    @DisplayName("[count] -> Should count a warning or an error line, and not an info line")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(CountTestCase.ArgumentsProvider.class)
    void shouldCountLogLine(CountTestCase testCase) {
        // given
        JobRun run = testCase.run();

        // when
        run.count(testCase.level());

        // then
        assertEquals(testCase.expectedState(), RunState.of(run));
    }
}
