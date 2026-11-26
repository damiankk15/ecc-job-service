package com.ecc.job.exception;

/**
 * Thrown when a {@code getJobs} request's {@code filter} parameter is malformed, names a field that isn't filterable, or pairs a field with an
 * operator it doesn't support (e.g. {@code after} on an enum field), or gives a value that doesn't match what the operator expects. Mapped by
 * {@link GlobalExceptionHandler} to {@code 400 Bad Request} with status {@code VALIDATION_ERROR} and code {@code "INVALID_REQUEST"}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public class InvalidFilterException extends RuntimeException {

    /**
     * Creates a new exception with the given message.
     *
     * @param message describes which part of the filter was rejected and why
     */
    public InvalidFilterException(String message) {
        super(message);
    }

    /**
     * Creates a new exception with the given message, caused by a failure to parse part of the filter.
     *
     * @param message describes which part of the filter was rejected and why
     * @param cause the parse failure (e.g. an invalid number, instant, enum constant, or JSON)
     */
    public InvalidFilterException(String message, Throwable cause) {
        super(message, cause);
    }
}
