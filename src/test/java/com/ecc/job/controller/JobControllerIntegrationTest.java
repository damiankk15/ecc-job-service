package com.ecc.job.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecc.job.dto.CreateJobRequest;
import com.ecc.job.entity.JobType;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class JobControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createJob_persistsAndReturnsRunningJob() throws Exception {
        CreateJobRequest request = new CreateJobRequest(JobType.COMPANY_LIST_UPDATE, List.of("GPW-create"));

        mockMvc
            .perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.jobStatus").value("RUNNING"))
            .andExpect(jsonPath("$.data.jobType").value("COMPANY_LIST_UPDATE"));
    }

    @Test
    void createJob_withMalformedBody_returnsInvalidRequest() throws Exception {
        mockMvc
            .perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content("{not-valid-json"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"));
    }

    @Test
    void createJob_withoutScope_returnsValidationError() throws Exception {
        CreateJobRequest request = new CreateJobRequest(JobType.COMPANY_LIST_UPDATE, List.of());

        mockMvc
            .perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].field").value("scope"));
    }

    @Test
    void createJob_withBlankScopeEntry_returnsValidationError() throws Exception {
        mockMvc
            .perform(post("/api/jobs").contentType(MediaType.APPLICATION_JSON).content("{\"jobType\":\"COMPANY_LIST_UPDATE\",\"scope\":[\" \"]}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].field").value("scope[0]"));
    }

    @Test
    void getJob_returnsCreatedJob() throws Exception {
        int id = (int) createJob(JobType.COMPANY_DETAILS_UPDATE, List.of("AMAZON-getJob"));

        mockMvc.perform(get("/api/jobs/{id}", id)).andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(id));
    }

    @Test
    void getJobs_filtersById() throws Exception {
        int id = (int) createJob(JobType.COMPANY_LIST_UPDATE, List.of("GPW-filterById"));

        mockMvc
            .perform(get("/api/jobs").param("filter", filter("id", "=", id)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data._embedded.items.length()").value(1))
            .andExpect(jsonPath("$.data._embedded.items[0].id").value(id));
    }

    @Test
    void getJobs_filtersByIdIsAnyOf() throws Exception {
        int firstId = (int) createJob(JobType.COMPANY_LIST_UPDATE, List.of("GPW-isAnyOf-1"));
        int secondId = (int) createJob(JobType.COMPANY_LIST_UPDATE, List.of("GPW-isAnyOf-2"));
        createJob(JobType.COMPANY_LIST_UPDATE, List.of("GPW-isAnyOf-3"));

        mockMvc
            .perform(get("/api/jobs").param("filter", filter("id", "isAnyOf", List.of(firstId, secondId))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data._embedded.items.length()").value(2));
    }

    @Test
    void getJobs_filtersByStartedAt() throws Exception {
        String response = mockMvc
            .perform(
                post("/api/jobs")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(new CreateJobRequest(JobType.COMPANY_LIST_UPDATE, List.of("GPW-filterStartedAt"))))
            )
            .andReturn()
            .getResponse()
            .getContentAsString();

        var created = objectMapper.readTree(response).path("data");
        int id = created.path("id").asInt();
        String startedAt = created.path("startedAt").asString();

        mockMvc
            .perform(
                get("/api/jobs").param(
                    "filter",
                    objectMapper.writeValueAsString(
                        List.of(Map.of("field", "startedAt", "operator", "is", "value", startedAt), Map.of("field", "scope", "operator", "equals", "value", "GPW-filterStartedAt"))
                    )
                )
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data._embedded.items.length()").value(1))
            .andExpect(jsonPath("$.data._embedded.items[0].id").value(id));
    }

    @Test
    void getJobs_filtersByScopeContains() throws Exception {
        int id = (int) createJob(JobType.COMPANY_LIST_UPDATE, List.of("GPW-contains-NEEDLE-suffix"));

        mockMvc
            .perform(get("/api/jobs").param("filter", filter("scope", "contains", "NEEDLE")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data._embedded.items.length()").value(1))
            .andExpect(jsonPath("$.data._embedded.items[0].id").value(id));
    }

    @Test
    void getJobs_filtersByJobStatusIsAnyOf() throws Exception {
        createJob(JobType.COMPANY_LIST_UPDATE, List.of("GPW-statusAnyOf"));

        mockMvc
            .perform(get("/api/jobs").param("filter", filter("jobStatus", "isAnyOf", List.of("RUNNING", "QUEUED"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data._embedded.items.length()").value(greaterThanOrEqualTo(1)));
    }

    @Test
    void getJobs_withMalformedStartedAt_returnsInvalidRequest() throws Exception {
        mockMvc
            .perform(get("/api/jobs").param("filter", filter("startedAt", "is", "not-a-date")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"));
    }

    @Test
    void getJobs_withUnfilterableField_returnsInvalidRequest() throws Exception {
        mockMvc
            .perform(get("/api/jobs").param("filter", filter("triggeredBy", "equals", "someone")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"));
    }

    @Test
    void getJobs_withUnsupportedOperatorForField_returnsInvalidRequest() throws Exception {
        mockMvc
            .perform(get("/api/jobs").param("filter", filter("jobType", "after", "COMPANY_LIST_UPDATE")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"));
    }

    @Test
    void getJobs_withMalformedFilterJson_returnsInvalidRequest() throws Exception {
        mockMvc
            .perform(get("/api/jobs").param("filter", "{not-valid-json"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"))
            .andExpect(jsonPath("$.errors[0].message").value("Malformed 'filter' parameter: expected a JSON array of criteria"));
    }

    @Test
    void getJobs_withNullCriterion_returnsInvalidRequest() throws Exception {
        mockMvc
            .perform(get("/api/jobs").param("filter", "[null]"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"));
    }

    @Test
    void getJobs_withCriterionMissingField_returnsInvalidRequest() throws Exception {
        mockMvc
            .perform(get("/api/jobs").param("filter", "[{\"operator\":\"equals\",\"value\":1}]"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"));
    }

    @Test
    void getJobs_withCriterionMissingOperator_returnsInvalidRequest() throws Exception {
        mockMvc
            .perform(get("/api/jobs").param("filter", "[{\"field\":\"scope\",\"value\":\"x\"}]"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"));
    }

    private String filter(String field, String operator, Object value) throws Exception {
        return objectMapper.writeValueAsString(List.of(Map.of("field", field, "operator", operator, "value", value)));
    }

    @Test
    void getJobs_sortedByScope_returnsInvalidRequest() throws Exception {
        mockMvc
            .perform(get("/api/jobs").param("sort", "scope"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"));
    }

    @Test
    void getJobs_sortedByCreatedAt_isAccepted() throws Exception {
        mockMvc.perform(get("/api/jobs").param("sort", "createdAt,desc")).andExpect(status().isOk());
    }

    @Test
    void cancelJob_onNonRunningJob_returnsInvalidState() throws Exception {
        long id = createJob(JobType.COMPANY_LIST_UPDATE, List.of("NewConnect-cancel"));

        mockMvc.perform(post("/api/jobs/{id}/cancel", id)).andExpect(status().isOk());

        mockMvc
            .perform(post("/api/jobs/{id}/cancel", id))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value("INVALID_STATE"))
            .andExpect(jsonPath("$.errors[0].code").value("INVALID_STATE"));
    }

    @Test
    void getJob_forNonExistentJob_returnsNotFoundError() throws Exception {
        mockMvc
            .perform(get("/api/jobs/{id}", 999_999))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value("NOT_FOUND_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("NOT_FOUND"))
            .andExpect(jsonPath("$.errors[0].message").value("Job with id 999999 not found"));
    }

    @Test
    void unknownPath_returnsNotFoundError() throws Exception {
        mockMvc
            .perform(get("/api/does-not-exist"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value("NOT_FOUND_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("NOT_FOUND"))
            .andExpect(jsonPath("$.errors[0].message").value("Resource not found"));
    }

    @Test
    void createJob_withUnsupportedMethod_returnsMethodNotAllowed() throws Exception {
        mockMvc
            .perform(put("/api/jobs"))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"));
    }

    @Test
    void createJob_withUnsupportedContentType_returnsUnsupportedMediaType() throws Exception {
        mockMvc
            .perform(post("/api/jobs").contentType(MediaType.TEXT_PLAIN).content("hello"))
            .andExpect(status().isUnsupportedMediaType())
            .andExpect(jsonPath("$.status").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.errors[0].code").value("INVALID_REQUEST"));
    }

    @Test
    void deleteJob_removesJob() throws Exception {
        long id = createJob(JobType.COMPANY_LIST_UPDATE, List.of("CDPROJEKT-delete"));

        mockMvc.perform(delete("/api/jobs/{id}", id)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/jobs/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void createJob_withOverlappingScope_queuesThenRunsOnceConflictClears() throws Exception {
        createJob(JobType.COMPANY_LIST_UPDATE, List.of("QUEUE-TEST"));
        long blockedId = createJob(JobType.COMPANY_LIST_UPDATE, List.of("QUEUE-TEST", "OTHER"));

        assertStatus(blockedId, "QUEUED");

        String finalStatus = pollForTerminalStatus(blockedId);

        assertThat(finalStatus).isEqualTo("SUCCEEDED");
    }

    @Test
    void createJob_withDisjointScope_bothRunImmediately() throws Exception {
        long firstId = createJob(JobType.COMPANY_LIST_UPDATE, List.of("DISJOINT-A"));
        long secondId = createJob(JobType.COMPANY_LIST_UPDATE, List.of("DISJOINT-B"));

        assertStatus(firstId, "RUNNING");
        assertStatus(secondId, "RUNNING");
    }

    @Test
    void cancelJob_onQueuedJob_transitionsToCancelled() throws Exception {
        createJob(JobType.COMPANY_LIST_UPDATE, List.of("CANCEL-QUEUE-TEST"));
        long queuedId = createJob(JobType.COMPANY_LIST_UPDATE, List.of("CANCEL-QUEUE-TEST"));

        assertStatus(queuedId, "QUEUED");

        mockMvc
            .perform(post("/api/jobs/{id}/cancel", queuedId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.jobStatus").value("CANCELLED"));
    }

    private void assertStatus(long id, String expectedStatus) throws Exception {
        mockMvc.perform(get("/api/jobs/{id}", id)).andExpect(jsonPath("$.data.jobStatus").value(expectedStatus));
    }

    private String pollForTerminalStatus(long id) throws Exception {
        for (int attempt = 0; attempt < 20; attempt++) {
            String status = fetchStatus(id);

            if (!status.equals("QUEUED") && !status.equals("RUNNING")) {
                return status;
            }

            Thread.sleep(50);
        }

        throw new AssertionError("Job " + id + " did not reach a terminal status in time");
    }

    private String fetchStatus(long id) throws Exception {
        String response = mockMvc.perform(get("/api/jobs/{id}", id)).andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(response).path("data").path("jobStatus").asString();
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
