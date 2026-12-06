package com.ecc.job.integration.runs;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobRun;
import com.ecc.job.integration.runs.testcase.RunApiTestCase;
import com.ecc.job.integration.support.AbstractJobServiceIntegrationTest;
import com.ecc.job.integration.support.Fixture;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;
import org.springframework.test.web.servlet.ResultActions;

class RunsIntegrationTest extends AbstractJobServiceIntegrationTest {

    @DisplayName("[runs] -> Should run jobs, list, read and cancel runs and take the reports of the executing service, or reject a second active run")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(RunApiTestCase.ArgumentsProvider.class)
    void shouldServeRuns(RunApiTestCase testCase) throws Exception {
        // given
        Job job = jobService.create(testCase.existingJob());
        JobRun run = jobService.runNow(job.getId(), List.of());

        // when
        ResultActions response = mockMvc.perform(testCase.request().apply(new Fixture(job.getId(), run.getId())));

        // then
        response.andExpect(status().is(testCase.expectedStatus().value())).andExpect(testCase.expectedBody());
    }
}
