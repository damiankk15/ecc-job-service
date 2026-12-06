package com.ecc.job.integration.upload;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecc.job.entity.Job;
import com.ecc.job.integration.support.AbstractJobServiceIntegrationTest;
import com.ecc.job.integration.support.Fixture;
import com.ecc.job.integration.upload.testcase.RunNowUploadTestCase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;
import org.springframework.test.web.servlet.ResultActions;

class StooqUploadIntegrationTest extends AbstractJobServiceIntegrationTest {

    @DisplayName("[stooq upload] -> Should run a stooq file backfill with one stooq file per scope entry, or reject missing, extra or invalid files")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(RunNowUploadTestCase.ArgumentsProvider.class)
    void shouldRunWithUploadedFiles(RunNowUploadTestCase testCase) throws Exception {
        // given
        Job job = jobService.create(testCase.existingJob());

        // when
        ResultActions response = mockMvc.perform(testCase.request().apply(new Fixture(job.getId(), 0)));

        // then
        response.andExpect(status().is(testCase.expectedStatus().value())).andExpect(testCase.expectedBody());
    }
}
