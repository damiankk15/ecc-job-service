package com.ecc.job.integration.logs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ecc.job.entity.Job;
import com.ecc.job.entity.JobRun;
import com.ecc.job.integration.logs.testcase.LogStreamTestCase;
import com.ecc.job.integration.support.AbstractJobServiceIntegrationTest;
import com.ecc.job.integration.support.Fixture;
import com.ecc.job.service.log.JobLogStreamRegistry;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ArgumentsSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;

class LogStreamIntegrationTest extends AbstractJobServiceIntegrationTest {

    @Autowired
    private JobLogStreamRegistry jobLogStreamRegistry;

    @DisplayName("[log stream] -> Should keep the log stream of a running run open with heartbeats, or answer 404 without a body for an unknown run")
    @ParameterizedTest(name = "[{index}] -> {argumentSetName}")
    @ArgumentsSource(LogStreamTestCase.ArgumentsProvider.class)
    void shouldStreamRunLogs(LogStreamTestCase testCase) throws Exception {
        // given
        Job job = jobService.create(testCase.existingJob());
        JobRun run = jobService.runNow(job.getId(), List.of());

        // when
        MvcResult result = mockMvc.perform(testCase.request().apply(new Fixture(job.getId(), run.getId()))).andReturn();
        jobLogStreamRegistry.sendHeartbeat();

        // then
        assertEquals(testCase.expectedStatus().value(), result.getResponse().getStatus());
        assertEquals(testCase.expectedOpen(), result.getRequest().isAsyncStarted());
        assertEquals(testCase.expectedHeartbeat(), result.getResponse().getContentAsString().contains(":keepalive"));
    }
}
