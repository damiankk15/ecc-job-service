package com.ecc.job.service.stooq;

/**
 * A file uploaded with a run, with the scope entry it is for.
 *
 * @param symbol the company symbol or market code the file is for
 * @param fileName the name of the uploaded file
 * @param content the text of the file
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record UploadedFile(String symbol, String fileName, String content) {}
