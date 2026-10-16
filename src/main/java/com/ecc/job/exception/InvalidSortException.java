package com.ecc.job.exception;

/**
 * Thrown when a request asks to sort by a property that isn't a single-valued column — most importantly {@code scope}, a {@code Job}'s
 * one-to-many collection. Sorting by it would force a join against its collection table, which fans a multi-value job's row out across the
 * result set and silently corrupts pagination (jobs missing from a page, inconsistent {@code totalElements} between sort directions) rather than
 * failing loudly. Mapped by {@link GlobalExceptionHandler} to {@code 400 Bad Request}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public class InvalidSortException extends RuntimeException {

    /**
     * Creates a new exception with the given message.
     *
     * @param message describes which sort property was rejected and why
     */
    public InvalidSortException(String message) {
        super(message);
    }
}
