package com.ecc.job.integration.support;

import com.ecc.job.dto.JobRequest;
import com.ecc.job.entity.JobParams;
import com.ecc.job.entity.JobType;
import com.ecc.job.entity.TriggerMode;
import com.ecc.job.service.JobService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "job.execution.mock-delay-ms=5000")
public abstract class AbstractJobServiceIntegrationTest {

    public static final String WARSAW_V = "Europe/Warsaw";
    public static final String CRON_V = "30 17 * * 1-5";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JsonMapper jsonMapper;

    @Autowired
    protected JobService jobService;

    public static JobRequest scheduledJob(String name, JobType jobType, List<String> scope) {
        return new JobRequest(name, jobType, scope, JobParams.NONE, TriggerMode.CRON, CRON_V, WARSAW_V, true);
    }

    public static JobRequest manualJob(String name, JobType jobType, List<String> scope, JobParams params) {
        return new JobRequest(name, jobType, scope, params, TriggerMode.MANUAL, null, WARSAW_V, true);
    }
}
