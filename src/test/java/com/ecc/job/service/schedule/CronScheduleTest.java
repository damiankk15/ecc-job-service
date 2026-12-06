package com.ecc.job.service.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ecc.job.service.schedule.testcase.NextTestCase;
import com.ecc.job.service.schedule.testcase.ParseTestCase;
import com.ecc.job.support.Outcome;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;
import org.springframework.scheduling.support.CronExpression;

class CronScheduleTest {

    @DisplayName("[parse] -> Should read a 5-field cron expression with the seconds set to 0, or reject a wrong number of fields or an invalid field")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(ParseTestCase.ArgumentsProvider.class)
    void shouldParseCronExpression(ParseTestCase testCase) {
        // given

        // when
        Outcome<CronExpression> cronExpression = Outcome.of(() -> CronSchedule.parse(testCase.expression()));

        // then
        assertEquals(testCase.expectedCronExpression(), cronExpression);
    }

    @DisplayName("[next] -> Should return the next occurrence after an instant in the time zone of the job, or reject an unknown time zone")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(NextTestCase.ArgumentsProvider.class)
    void shouldReturnNextOccurrence(NextTestCase testCase) {
        // given

        // when
        Outcome<Instant> next = Outcome.of(() -> CronSchedule.next(testCase.expression(), testCase.timeZone(), testCase.after()));

        // then
        assertEquals(testCase.expectedNext(), next);
    }
}
