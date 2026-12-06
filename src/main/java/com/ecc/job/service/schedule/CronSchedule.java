package com.ecc.job.service.schedule;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.regex.Pattern;
import org.springframework.scheduling.support.CronExpression;

/**
 * The 5-field cron expressions of the jobs ({@code minute hour day-of-month month day-of-week}, e.g. {@code 30 17 * * 1-5}), read in the time
 * zone of the job.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public final class CronSchedule {

    private static final Pattern WHITESPACE = Pattern.compile("\s+");
    private static final int FIELD_COUNT = 5;

    private CronSchedule() {}

    /**
     * Parses a 5-field cron expression.
     *
     * @param expression the expression
     * @return the Spring cron expression, with the seconds field set to 0
     * @throws IllegalArgumentException with a message for the user if the expression does not have 5 fields or a field is invalid
     */
    public static CronExpression parse(String expression) {
        String trimmed = expression == null ? "" : expression.trim();
        String[] fields = trimmed.isEmpty() ? new String[0] : WHITESPACE.split(trimmed);

        if (fields.length != FIELD_COUNT) {
            throw new IllegalArgumentException("expected 5 fields (minute hour day-of-month month day-of-week), got " + fields.length);
        }

        return CronExpression.parse("0 " + String.join(" ", fields));
    }

    /**
     * Returns the first occurrence of a schedule after an instant.
     *
     * @param expression a valid 5-field cron expression
     * @param timeZone the time zone the expression is read in
     * @param after the instant to start from (exclusive)
     * @return the next occurrence, or {@code null} if the schedule never occurs again
     */
    public static Instant next(String expression, String timeZone, Instant after) {
        ZonedDateTime next = parse(expression).next(after.atZone(ZoneId.of(timeZone)));

        return next == null ? null : next.toInstant();
    }
}
