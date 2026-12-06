package com.ecc.job.exception;

/**
 * Thrown when a request is well-formed but breaks a rule of the job type, e.g. a backfill without a source or an invalid cron expression.
 * Answered with {@code 400} and a {@code VALIDATION_ERROR} naming the field.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public class ValidationException extends RuntimeException {

    private final String field;

    /**
     * Creates the exception.
     *
     * @param field the request field the rule is about, e.g. {@code params} or {@code cronExpression}
     * @param message the message for the user
     */
    public ValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    /**
     * Returns the request field the rule is about.
     *
     * @return the field name
     */
    public String getField() {
        return field;
    }
}
