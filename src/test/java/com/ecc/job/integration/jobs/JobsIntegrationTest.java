package com.ecc.job.integration.jobs;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecc.job.entity.Job;
import com.ecc.job.integration.jobs.testcase.JobApiTestCase;
import com.ecc.job.integration.support.AbstractJobServiceIntegrationTest;
import com.ecc.job.integration.support.Fixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;
import org.springframework.test.web.servlet.ResultActions;

class JobsIntegrationTest extends AbstractJobServiceIntegrationTest {

    @DisplayName("[jobs] -> Should create, list, read, replace, pause and delete jobs, or reject invalid jobs, filters and unknown ids")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(JobApiTestCase.ArgumentsProvider.class)
    void shouldServeJobs(JobApiTestCase testCase) throws Exception {
        // given
        Job job = jobService.create(testCase.existingJob());

        // when
        ResultActions response = mockMvc.perform(testCase.request().apply(new Fixture(job.getId(), 0)));

        // then
        response.andExpect(status().is(testCase.expectedStatus().value())).andExpect(testCase.expectedBody());
    }
}
