package com.ecc.job.controller;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;

import com.ecc.job.dto.CreateJobRequest;
import com.ecc.job.entity.JobType;
import com.ecc.job.service.log.JobLogStreamRegistry;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "job.execution.mock-delay-ms=5000")
class JobLogStreamHeartbeatIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JobLogStreamRegistry jobLogStreamRegistry;

    @Test
    void streamJobLogs_forRunningJob_staysOpenAndReceivesHeartbeat() throws Exception {
        long id = createJob(JobType.COMPANY_LIST_UPDATE, List.of("GPW-heartbeat"));

        MvcResult result = mockMvc.perform(get("/api/jobs/{jobId}/logs/stream", id)).andExpect(request().asyncStarted()).andReturn();

        jobLogStreamRegistry.sendHeartbeat();

        String content = result.getResponse().getContentAsString();

        assertTrue(result.getRequest().isAsyncStarted(), "Expected the stream of a running job to stay open");
        assertThat(content, containsString(":keepalive"));
    }

    private long createJob(JobType jobType, List<String> scope) throws Exception {
        CreateJobRequest request = new CreateJobRequest(jobType, scope);

        String response = mockMvc
            .perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andReturn()
            .getResponse()
            .getContentAsString();

        return objectMapper.readTree(response).path("data").path("id").asLong();
    }
}
