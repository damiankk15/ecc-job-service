package com.ecc.job.dto;

/**
 * Status values used in the {@link ApiResponse} envelope returned by job-service's endpoints. The values mirror the {@code ApiResponseStatus}
 * enum used on the frontend (and in the Gateway), except {@code NETWORK_ERROR}, which the frontend sets on the client side when no response is
 * received.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public enum ApiResponseStatus {
    /** The request succeeded. */
    OK,
    /** The request failed validation. */
    VALIDATION_ERROR,
    /** The requested resource does not exist. */
    NOT_FOUND_ERROR,
    /** The request is not authenticated: credentials or the access token are missing or invalid. */
    BAD_CREDENTIALS,
    /** The caller is authenticated but not allowed to perform the request. */
    FORBIDDEN,
    /** A service needed to handle the request cannot be reached. */
    SERVICE_UNAVAILABLE,
    /** The request is valid but conflicts with the current state of the resource (e.g. cancelling a job that already finished). */
    INVALID_STATE,
    /** The server failed unexpectedly while handling the request. */
    INTERNAL_ERROR,
}
