package com.ecc.job.service.stooq;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ecc.job.service.stooq.testcase.ParseTestCase;
import com.ecc.job.support.Outcome;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;

class StooqCsvParserTest {

    @DisplayName("[parse] -> Should return the sessions of an English or Polish stooq daily export, or reject a text that is not one")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(ParseTestCase.ArgumentsProvider.class)
    void shouldParseStooqExport(ParseTestCase testCase) {
        // given

        // when
        Outcome<StooqFile> stooqFile = Outcome.of(() -> StooqCsvParser.parse(testCase.text()));

        // then
        assertEquals(testCase.expectedStooqFile(), stooqFile);
    }
}
