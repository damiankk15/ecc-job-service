package com.ecc.job.dto;

import com.ecc.job.entity.JobRunFile;

/**
 * A stooq CSV uploaded with a run, as the executing service reads it.
 *
 * @param symbol the scope entry the file belongs to: a company symbol or a market code
 * @param fileName the name of the uploaded file
 * @param content the CSV text
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record RunFileContent(String symbol, String fileName, String content) {
    /**
     * Creates the content of an uploaded file.
     *
     * @param file the stored file
     * @return its symbol, name and text
     */
    public static RunFileContent of(JobRunFile file) {
        return new RunFileContent(file.getSymbol(), file.getFileName(), file.getContent());
    }
}
