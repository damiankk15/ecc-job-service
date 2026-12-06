package com.ecc.job.service.stooq;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ecc.job.service.stooq.testcase.CheckTestCase;
import com.ecc.job.support.Outcome;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;

class StooqUploadCheckerTest {

    @DisplayName("[check] -> Should return the sessions of one stooq file per scope entry, or reject missing, extra, duplicate or invalid files")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(CheckTestCase.ArgumentsProvider.class)
    void shouldCheckUploadedFiles(CheckTestCase testCase) {
        // given

        // when
        Outcome<List<CheckedUpload>> checkedUploads = Outcome.of(() -> StooqUploadChecker.check(testCase.files(), testCase.scope()));

        // then
        assertEquals(testCase.expectedCheckedUploads(), checkedUploads);
    }
}
