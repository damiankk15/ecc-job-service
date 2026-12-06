package com.ecc.job.integration.upload.testcase;

import static com.ecc.job.integration.support.AbstractJobServiceIntegrationTest.manualJob;
import static com.ecc.job.integration.support.ResultMatchers.matchAll;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.ecc.job.dto.JobRequest;
import com.ecc.job.entity.BackfillSource;
import com.ecc.job.entity.JobParams;
import com.ecc.job.entity.JobType;
import com.ecc.job.integration.support.Fixture;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultMatcher;

@Builder
public record RunNowUploadTestCase(
    // input
    JobRequest existingJob,
    Function<Fixture, RequestBuilder> request,
    // expected results
    HttpStatus expectedStatus,
    ResultMatcher expectedBody
) {
    private static final String RUN_NOW_PATH_V = "/api/jobs/{jobId}/run-now";
    private static final String CSV_V =
        "Date,Open,High,Low,Close,Volume\n2026-11-30,10.5,11.2,10.1,11.0,120500\n2026-12-01,11.0,11.4,10.8,11.3,98000\n";
    private static final String FILE_F = "file";
    private static final String SYMBOL_F = "symbol";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("Run without files", withoutFilesTestCase()),
                argumentSet("Company without a file", missingFileTestCase()),
                argumentSet("File for a company outside the scope", outsideScopeTestCase()),
                argumentSet("File without its company", fileWithoutSymbolTestCase()),
                argumentSet("File that is not a stooq export", notStooqTestCase()),
                argumentSet("Files for a job that takes none", filesForOtherJobTestCase()),

                // positive test cases
                argumentSet("One stooq file per company", oneFilePerCompanyTestCase())
            );
        }
    }

    private static RunNowUploadTestCase withoutFilesTestCase() {
        return RunNowUploadTestCase.builder()
            .existingJob(stooqBackfill("ACP", "ALR"))
            .request(fixture -> post(RUN_NOW_PATH_V, fixture.jobId()))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(fileError("Upload the stooq files of this run."))
            .build();
    }

    private static RunNowUploadTestCase missingFileTestCase() {
        return RunNowUploadTestCase.builder()
            .existingJob(stooqBackfill("ALE", "ATT"))
            .request(fixture -> multipart(RUN_NOW_PATH_V, fixture.jobId()).file(csv("ale_d.csv", CSV_V)).param(SYMBOL_F, "ALE"))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(fileError("Missing files for ATT: one file per entry of the scope."))
            .build();
    }

    private static RunNowUploadTestCase outsideScopeTestCase() {
        return RunNowUploadTestCase.builder()
            .existingJob(stooqBackfill("BDX"))
            .request(fixture ->
                multipart(RUN_NOW_PATH_V, fixture.jobId()).file(csv("bdx_d.csv", CSV_V)).file(csv("kgh_d.csv", CSV_V)).param(SYMBOL_F, "BDX", "KGH")
            )
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(fileError("KGH not in the scope of the job."))
            .build();
    }

    private static RunNowUploadTestCase fileWithoutSymbolTestCase() {
        return RunNowUploadTestCase.builder()
            .existingJob(stooqBackfill("CCC"))
            .request(fixture -> multipart(RUN_NOW_PATH_V, fixture.jobId()).file(csv("ccc_d.csv", CSV_V)))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(fileError("Every file needs the company or market it is for."))
            .build();
    }

    private static RunNowUploadTestCase notStooqTestCase() {
        return RunNowUploadTestCase.builder()
            .existingJob(stooqBackfill("CPS"))
            .request(fixture -> multipart(RUN_NOW_PATH_V, fixture.jobId()).file(csv("cps.csv", "Symbol,Price\nCPS,20.1\n")).param(SYMBOL_F, "CPS"))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(fileError("cps.csv: This is not a stooq daily export: the first line should be Date,Open,High,Low,Close,Volume."))
            .build();
    }

    private static RunNowUploadTestCase filesForOtherJobTestCase() {
        return RunNowUploadTestCase.builder()
            .existingJob(manualJob("Quotes", JobType.COMPANY_QUOTES_UPDATE, List.of("DNP"), JobParams.NONE))
            .request(fixture -> multipart(RUN_NOW_PATH_V, fixture.jobId()).file(csv("dnp_d.csv", CSV_V)).param(SYMBOL_F, "DNP"))
            .expectedStatus(HttpStatus.BAD_REQUEST)
            .expectedBody(fileError("Only a stooq file backfill takes files."))
            .build();
    }

    private static RunNowUploadTestCase oneFilePerCompanyTestCase() {
        return RunNowUploadTestCase.builder()
            .existingJob(stooqBackfill("CDR", "PKN"))
            .request(fixture ->
                multipart(RUN_NOW_PATH_V, fixture.jobId()).file(csv("pkn_d.csv", CSV_V)).file(csv("cdr_d.csv", CSV_V)).param(SYMBOL_F, "pkn", " cdr ")
            )
            .expectedStatus(HttpStatus.CREATED)
            .expectedBody(
                matchAll(
                    jsonPath("$.data.trigger").value("MANUAL"),
                    jsonPath("$.data.params.source").value("STOOQ_FILE"),
                    jsonPath("$.data.params.files.length()").value(2),
                    jsonPath("$.data.params.files[0].symbol").value("PKN"),
                    jsonPath("$.data.params.files[0].fileName").value("pkn_d.csv"),
                    jsonPath("$.data.params.files[0].from").value("2026-11-30"),
                    jsonPath("$.data.params.files[0].to").value("2026-12-01"),
                    jsonPath("$.data.params.files[0].sessions").value(2),
                    jsonPath("$.data.params.files[1].symbol").value("CDR")
                )
            )
            .build();
    }

    private static JobRequest stooqBackfill(String... scope) {
        return manualJob(
            "Stooq history",
            JobType.COMPANY_QUOTES_BACKFILL,
            List.of(scope),
            new JobParams(null, BackfillSource.STOOQ_FILE, null, null)
        );
    }

    private static MockMultipartFile csv(String fileName, String content) {
        return new MockMultipartFile(FILE_F, fileName, "text/csv", content.getBytes(StandardCharsets.UTF_8));
    }

    private static ResultMatcher fileError(String message) {
        return matchAll(
            jsonPath("$.status").value("VALIDATION_ERROR"),
            jsonPath("$.errors[0].field").value(FILE_F),
            jsonPath("$.errors[0].message").value(message)
        );
    }
}
