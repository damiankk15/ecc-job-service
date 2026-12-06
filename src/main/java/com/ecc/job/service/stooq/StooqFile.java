package com.ecc.job.service.stooq;

import java.time.LocalDate;

/**
 * What a daily CSV exported from stooq.pl contains, after it was checked.
 *
 * @param sessions how many sessions the file has
 * @param from the first session
 * @param to the last session
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public record StooqFile(int sessions, LocalDate from, LocalDate to) {}
