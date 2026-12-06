package com.ecc.job.service.stooq.testcase;

import static com.ecc.job.support.Outcome.returned;
import static com.ecc.job.support.Outcome.thrown;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.ecc.job.service.stooq.StooqFile;
import com.ecc.job.support.Outcome;
import java.time.LocalDate;
import java.util.stream.Stream;
import lombok.Builder;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.support.ParameterDeclarations;

@Builder
public record ParseTestCase(
    // input
    String text,
    // expected results
    Outcome<StooqFile> expectedStooqFile
) {
    private static final String ENGLISH_HEADER_V = "Date,Open,High,Low,Close,Volume";
    private static final String POLISH_HEADER_V = "Data,Otwarcie,Najwyzszy,Najnizszy,Zamkniecie,Wolumen";
    private static final String INDEX_HEADER_V = "Date,Open,High,Low,Close";
    private static final String FIRST_SESSION_LINE_V = "2026-11-30,10.5,11.2,10.1,11.0,120500";
    private static final String SECOND_SESSION_LINE_V = "2026-12-01,11.0,11.4,10.8,11.3,98000";
    private static final String THIRD_SESSION_LINE_V = "2026-12-02,11.3,11.9,11.1,11.8,143200";
    private static final String NOT_A_SESSION_LINE_V = "2026-12-03,n/a,11.9,11.1,11.8,143200";
    private static final LocalDate FIRST_SESSION_V = LocalDate.of(2026, 11, 30);
    private static final LocalDate LAST_SESSION_V = LocalDate.of(2026, 12, 2);
    private static final String EMPTY_FILE_R = "The file is empty.";
    private static final String NOT_STOOQ_R = "This is not a stooq daily export: the first line should be Date,Open,High,Low,Close,Volume.";
    private static final String NO_SESSIONS_R = "The file has no sessions.";
    private static final String NOT_A_SESSION_R = "Line 3 is not a session: \"2026-12-03,n/a,11.9,11.1,11.8,143200\".";

    public static class ArgumentsProvider implements org.junit.jupiter.params.provider.ArgumentsProvider {

        @Override
        public Stream<? extends Arguments> provideArguments(ParameterDeclarations parameters, ExtensionContext context) {
            return Stream.of(
                // negative test cases
                argumentSet("Empty file", emptyFileTestCase()),
                argumentSet("Blank lines only", blankLinesOnlyTestCase()),
                argumentSet("Other CSV", otherCsvTestCase()),
                argumentSet("Header without sessions", headerWithoutSessionsTestCase()),
                argumentSet("Line that is not a session", notASessionTestCase()),

                // positive test cases
                argumentSet("English export", englishExportTestCase()),
                argumentSet("Polish export", polishExportTestCase()),
                argumentSet("Index export without volume", indexExportTestCase()),
                argumentSet("Export saved by Excel with byte order mark and CRLF", excelExportTestCase()),
                argumentSet("Sessions newest first", newestFirstTestCase())
            );
        }
    }

    private static ParseTestCase emptyFileTestCase() {
        return ParseTestCase.builder().text("").expectedStooqFile(thrown(IllegalArgumentException.class, EMPTY_FILE_R)).build();
    }

    private static ParseTestCase blankLinesOnlyTestCase() {
        return ParseTestCase.builder().text("\n  \n\r\n").expectedStooqFile(thrown(IllegalArgumentException.class, EMPTY_FILE_R)).build();
    }

    private static ParseTestCase otherCsvTestCase() {
        return ParseTestCase.builder()
            .text(lines("Symbol,Name,Price", "CDR,CD Projekt,150.5"))
            .expectedStooqFile(thrown(IllegalArgumentException.class, NOT_STOOQ_R))
            .build();
    }

    private static ParseTestCase headerWithoutSessionsTestCase() {
        return ParseTestCase.builder().text(lines(ENGLISH_HEADER_V)).expectedStooqFile(thrown(IllegalArgumentException.class, NO_SESSIONS_R)).build();
    }

    private static ParseTestCase notASessionTestCase() {
        return ParseTestCase.builder()
            .text(lines(ENGLISH_HEADER_V, FIRST_SESSION_LINE_V, NOT_A_SESSION_LINE_V))
            .expectedStooqFile(thrown(IllegalArgumentException.class, NOT_A_SESSION_R))
            .build();
    }

    private static ParseTestCase englishExportTestCase() {
        return ParseTestCase.builder()
            .text(lines(ENGLISH_HEADER_V, FIRST_SESSION_LINE_V, SECOND_SESSION_LINE_V, THIRD_SESSION_LINE_V))
            .expectedStooqFile(returned(new StooqFile(3, FIRST_SESSION_V, LAST_SESSION_V)))
            .build();
    }

    private static ParseTestCase polishExportTestCase() {
        return ParseTestCase.builder()
            .text(lines(POLISH_HEADER_V, FIRST_SESSION_LINE_V, SECOND_SESSION_LINE_V, THIRD_SESSION_LINE_V))
            .expectedStooqFile(returned(new StooqFile(3, FIRST_SESSION_V, LAST_SESSION_V)))
            .build();
    }

    private static ParseTestCase indexExportTestCase() {
        return ParseTestCase.builder()
            .text(lines(INDEX_HEADER_V, "2026-11-30,2400.1,2412.5,2391.0,2405.7", "2026-12-02,2405.7,2420.0,2399.3,2418.2"))
            .expectedStooqFile(returned(new StooqFile(2, FIRST_SESSION_V, LAST_SESSION_V)))
            .build();
    }

    private static ParseTestCase excelExportTestCase() {
        return ParseTestCase.builder()
            .text("﻿" + ENGLISH_HEADER_V + "\r\n" + FIRST_SESSION_LINE_V + "\r\n" + THIRD_SESSION_LINE_V + "\r\n")
            .expectedStooqFile(returned(new StooqFile(2, FIRST_SESSION_V, LAST_SESSION_V)))
            .build();
    }

    private static ParseTestCase newestFirstTestCase() {
        return ParseTestCase.builder()
            .text(lines(ENGLISH_HEADER_V, THIRD_SESSION_LINE_V, SECOND_SESSION_LINE_V, FIRST_SESSION_LINE_V))
            .expectedStooqFile(returned(new StooqFile(3, FIRST_SESSION_V, LAST_SESSION_V)))
            .build();
    }

    private static String lines(String... lines) {
        return String.join("\n", lines) + "\n";
    }
}
