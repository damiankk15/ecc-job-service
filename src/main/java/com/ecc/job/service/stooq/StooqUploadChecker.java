package com.ecc.job.service.stooq;

import com.ecc.job.exception.ValidationException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks the files uploaded with a run of a stooq file backfill: exactly one file per scope entry of the job, each a stooq daily export.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public final class StooqUploadChecker {

    /** The request field the errors of the upload are reported for. */
    public static final String FIELD = "file";

    private StooqUploadChecker() {}

    /**
     * Checks the files of a run.
     *
     * @param files the uploaded files, each with the scope entry it is for (already upper case)
     * @param scope the scope of the job
     * @return the files with their sessions, in upload order
     * @throws ValidationException naming the field {@value #FIELD} when no file was sent, an entry has no file or two, a file is for an entry
     *     outside the scope, or a file is not a stooq daily export
     */
    public static List<CheckedUpload> check(List<UploadedFile> files, List<String> scope) {
        if (files.isEmpty()) {
            throw new ValidationException(FIELD, "Upload the stooq files of this run.");
        }

        List<String> symbols = files.stream().map(UploadedFile::symbol).toList();
        List<String> outside = symbols
            .stream()
            .filter(symbol -> !scope.contains(symbol))
            .toList();
        List<String> missing = scope
            .stream()
            .filter(key -> !symbols.contains(key))
            .toList();

        if (symbols.stream().anyMatch(String::isBlank)) {
            throw new ValidationException(FIELD, "Every file needs the company or market it is for.");
        }

        if (!outside.isEmpty()) {
            throw new ValidationException(FIELD, String.join(", ", outside) + " not in the scope of the job.");
        }

        Set<String> distinct = new HashSet<>(symbols);

        if (distinct.size() != symbols.size()) {
            throw new ValidationException(FIELD, "Two files for the same company or market.");
        }

        if (!missing.isEmpty()) {
            throw new ValidationException(FIELD, "Missing files for " + String.join(", ", missing) + ": one file per entry of the scope.");
        }

        List<CheckedUpload> checked = new ArrayList<>();

        for (UploadedFile file : files) {
            try {
                checked.add(new CheckedUpload(file, StooqCsvParser.parse(file.content())));
            } catch (IllegalArgumentException e) {
                throw new ValidationException(FIELD, file.fileName() + ": " + e.getMessage());
            }
        }

        return checked;
    }
}
