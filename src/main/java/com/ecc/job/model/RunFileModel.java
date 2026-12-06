package com.ecc.job.model;

import com.ecc.job.entity.JobRunFile;
import java.time.LocalDate;

/**
 * A file uploaded with a run, without its content.
 *
 * @param symbol the scope entry the file is for
 * @param fileName the name of the uploaded file
 * @param from the first session of the file
 * @param to the last session of the file
 * @param sessions how many sessions the file has
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record RunFileModel(String symbol, String fileName, LocalDate from, LocalDate to, int sessions) {
    /**
     * Describes a file.
     *
     * @param file the file
     * @return its description
     */
    public static RunFileModel of(JobRunFile file) {
        return new RunFileModel(file.getSymbol(), file.getFileName(), file.getFirstSession(), file.getLastSession(), file.getSessions());
    }
}
