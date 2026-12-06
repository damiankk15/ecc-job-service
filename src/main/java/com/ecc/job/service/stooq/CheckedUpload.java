package com.ecc.job.service.stooq;

/**
 * An uploaded file that passed the checks, with what it contains.
 *
 * @param file the uploaded file
 * @param stooqFile its sessions
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record CheckedUpload(UploadedFile file, StooqFile stooqFile) {}
