package com.ecc.job.exception;

/**
 * Thrown when a request refers to a resource (e.g. a job) that doesn't exist. Mapped by {@link GlobalExceptionHandler} to {@code 404 Not Found} with
 * status {@code NOT_FOUND_ERROR} and code {@code "NOT_FOUND"}.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public class ResourceNotFoundException extends RuntimeException {

    /**
     * Creates a new exception with the given message.
     *
     * @param message describes which resource was not found
     */
    public ResourceNotFoundException(String message) {
        super(message);
    }

    /**
     * Creates a new exception for a job that doesn't exist, so every caller reports a missing job with the same message.
     *
     * @param id the id of the missing job
     * @return a new exception with the message {@code "Job with id <id> not found"}
     */
    public static ResourceNotFoundException forJob(long id) {
        return new ResourceNotFoundException("Job with id " + id + " not found");
    }

    /**
     * Creates a new exception for a run that doesn't exist, so every caller reports a missing run with the same message.
     *
     * @param id the id of the missing run
     * @return a new exception with the message {@code "Run with id <id> not found"}
     */
    public static ResourceNotFoundException forRun(long id) {
        return new ResourceNotFoundException("Run with id " + id + " not found");
    }
}
