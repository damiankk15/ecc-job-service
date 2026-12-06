package com.ecc.job.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ecc.job.entity.JobDefinition;
import com.ecc.job.service.testcase.ValidateTestCase;
import com.ecc.job.support.Outcome;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;

class JobDefinitionValidatorTest {

    private final JobDefinitionValidator validator = new JobDefinitionValidator(Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneOffset.UTC));

    @DisplayName(
        "[validate] -> Should return the normalized settings of a job, or reject the parameters, schedule or time zone its type does not allow"
    )
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(ValidateTestCase.ArgumentsProvider.class)
    void shouldValidateJob(ValidateTestCase testCase) {
        // given

        // when
        Outcome<JobDefinition> definition = Outcome.of(() -> validator.validate(testCase.request()));

        // then
        assertEquals(testCase.expectedDefinition(), definition);
    }
}
