package com.ecc.job.service.stooq.testcase;

import static com.ecc.job.support.Outcome.returned;
import static com.ecc.job.support.Outcome.thrown;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.ecc.job.exception.ValidationException;
import com.ecc.job.service.stooq.CheckedUpload;
import com.ecc.job.service.stooq.StooqFile;
import com.ecc.job.service.stooq.UploadedFile;
import com.ecc.job.support.Outcome;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;

@Builder
public record CheckTestCase(
    // input
    List<UploadedFile> files,
    List<String> scope,
    // expected results
    Outcome<List<CheckedUpload>> expectedCheckedUploads
) {
    private static final String CDR_V = "CDR";
    private static final String PKN_V = "PKN";
    private static final String KGH_V = "KGH";
    private static final String CSV_V =
        "Date,Open,High,Low,Close,Volume\n2026-11-30,10.5,11.2,10.1,11.0,120500\n2026-12-01,11.0,11.4,10.8,11.3,98000\n";
    private static final StooqFile STOOQ_FILE_V = new StooqFile(2, LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 1));
    private static final String NO_FILES_R = "Upload the stooq files of this run.";
    private static final String NO_SYMBOL_R = "Every file needs the company or market it is for.";
    private static final String OUTSIDE_SCOPE_R = "KGH not in the scope of the job.";
    private static final String DUPLICATE_R = "Two files for the same company or market.";
    private static final String MISSING_R = "Missing files for PKN: one file per entry of the scope.";
    private static final String NOT_STOOQ_R =
        "pkn_d.csv: This is not a stooq daily export: the first line should be Date,Open,High,Low,Close,Volume.";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("No files", noFilesTestCase()),
                argumentSet("File without a symbol", noSymbolTestCase()),
                argumentSet("File outside the scope", outsideScopeTestCase()),
                argumentSet("Two files for one company", duplicateTestCase()),
                argumentSet("Company without a file", missingTestCase()),
                argumentSet("File that is not a stooq export", notStooqTestCase()),

                // positive test cases
                argumentSet("One file per company", oneFilePerCompanyTestCase()),
                argumentSet("Files in another order than the scope", otherOrderTestCase())
            );
        }
    }

    private static CheckTestCase noFilesTestCase() {
        return CheckTestCase.builder()
            .files(List.of())
            .scope(List.of(CDR_V))
            .expectedCheckedUploads(thrown(ValidationException.class, NO_FILES_R))
            .build();
    }

    private static CheckTestCase noSymbolTestCase() {
        return CheckTestCase.builder()
            .files(List.of(file(" ", "cdr_d.csv", CSV_V)))
            .scope(List.of(CDR_V))
            .expectedCheckedUploads(thrown(ValidationException.class, NO_SYMBOL_R))
            .build();
    }

    private static CheckTestCase outsideScopeTestCase() {
        return CheckTestCase.builder()
            .files(List.of(file(CDR_V, "cdr_d.csv", CSV_V), file(KGH_V, "kgh_d.csv", CSV_V)))
            .scope(List.of(CDR_V))
            .expectedCheckedUploads(thrown(ValidationException.class, OUTSIDE_SCOPE_R))
            .build();
    }

    private static CheckTestCase duplicateTestCase() {
        return CheckTestCase.builder()
            .files(List.of(file(CDR_V, "cdr_d.csv", CSV_V), file(CDR_V, "cdr_d (1).csv", CSV_V)))
            .scope(List.of(CDR_V, PKN_V))
            .expectedCheckedUploads(thrown(ValidationException.class, DUPLICATE_R))
            .build();
    }

    private static CheckTestCase missingTestCase() {
        return CheckTestCase.builder()
            .files(List.of(file(CDR_V, "cdr_d.csv", CSV_V)))
            .scope(List.of(CDR_V, PKN_V))
            .expectedCheckedUploads(thrown(ValidationException.class, MISSING_R))
            .build();
    }

    private static CheckTestCase notStooqTestCase() {
        return CheckTestCase.builder()
            .files(List.of(file(CDR_V, "cdr_d.csv", CSV_V), file(PKN_V, "pkn_d.csv", "Symbol,Price\nPKN,60.1\n")))
            .scope(List.of(CDR_V, PKN_V))
            .expectedCheckedUploads(thrown(ValidationException.class, NOT_STOOQ_R))
            .build();
    }

    private static CheckTestCase oneFilePerCompanyTestCase() {
        return CheckTestCase.builder()
            .files(List.of(file(CDR_V, "cdr_d.csv", CSV_V), file(PKN_V, "pkn_d.csv", CSV_V)))
            .scope(List.of(CDR_V, PKN_V))
            .expectedCheckedUploads(
                returned(
                    List.of(
                        new CheckedUpload(file(CDR_V, "cdr_d.csv", CSV_V), STOOQ_FILE_V),
                        new CheckedUpload(file(PKN_V, "pkn_d.csv", CSV_V), STOOQ_FILE_V)
                    )
                )
            )
            .build();
    }

    private static CheckTestCase otherOrderTestCase() {
        return CheckTestCase.builder()
            .files(List.of(file(PKN_V, "pkn_d.csv", CSV_V), file(CDR_V, "cdr_d.csv", CSV_V)))
            .scope(List.of(CDR_V, PKN_V))
            .expectedCheckedUploads(
                returned(
                    List.of(
                        new CheckedUpload(file(PKN_V, "pkn_d.csv", CSV_V), STOOQ_FILE_V),
                        new CheckedUpload(file(CDR_V, "cdr_d.csv", CSV_V), STOOQ_FILE_V)
                    )
                )
            )
            .build();
    }

    private static UploadedFile file(String symbol, String fileName, String content) {
        return new UploadedFile(symbol, fileName, content);
    }
}
