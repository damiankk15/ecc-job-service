package com.ecc.job.exception;

import com.ecc.job.dto.ApiError;
import com.ecc.job.dto.ApiResponse;
import com.ecc.job.dto.ApiResponseStatus;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Translates exceptions thrown anywhere in the request-handling chain into the API's standard {@link ApiResponse} error envelope, so every failure —
 * expected or not — comes back in the same shape. As in the Gateway, the envelope's {@link ApiResponseStatus} gives the category of the failure and
 * each {@link ApiError#code()} the specific reason.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final ApiResponse<Void> MALFORMED_BODY_RESPONSE = ApiResponse.error(
        ApiResponseStatus.VALIDATION_ERROR,
        List.of(new ApiError("INVALID_REQUEST", "Malformed request body", null))
    );

    private static final ApiResponse<Void> RESOURCE_NOT_FOUND_RESPONSE = ApiResponse.error(
        ApiResponseStatus.NOT_FOUND_ERROR,
        List.of(new ApiError("NOT_FOUND", "Resource not found", null))
    );

    private static final ApiResponse<Void> INTERNAL_ERROR_RESPONSE = ApiResponse.error(
        ApiResponseStatus.INTERNAL_ERROR,
        List.of(new ApiError("INTERNAL_ERROR", "Unexpected error", null))
    );

    /**
     * Handles a missing resource.
     *
     * @param ex the exception
     * @return {@code 404 Not Found} with status {@link ApiResponseStatus#NOT_FOUND_ERROR} and code {@code "NOT_FOUND"}
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiResponse<Void> handleResourceNotFound(ResourceNotFoundException ex) {
        return error(ApiResponseStatus.NOT_FOUND_ERROR, "NOT_FOUND", ex.getMessage());
    }

    /**
     * Handles a query/path parameter that couldn't be converted to its declared type (e.g. an unparseable ISO-8601 instant).
     *
     * @param ex the exception
     * @return {@code 400 Bad Request} with status {@link ApiResponseStatus#VALIDATION_ERROR} and code {@code "INVALID_REQUEST"}
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return error(ApiResponseStatus.VALIDATION_ERROR, "INVALID_REQUEST", "Invalid value for '" + ex.getName() + "': " + ex.getValue());
    }

    /**
     * Handles a request body that couldn't be read (e.g. malformed JSON, or a value of the wrong JSON type for its field).
     *
     * @param ex the exception
     * @return {@code 400 Bad Request} with status {@link ApiResponseStatus#VALIDATION_ERROR} and code {@code "INVALID_REQUEST"}
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return MALFORMED_BODY_RESPONSE;
    }

    /**
     * Handles a request that breaks a rule of the job type, naming the field the rule is about.
     *
     * @param ex the rule that was broken
     * @return a {@code 400} body with status {@code VALIDATION_ERROR} and the field
     */
    @ExceptionHandler(ValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleValidationRule(ValidationException ex) {
        return ApiResponse.error(ApiResponseStatus.VALIDATION_ERROR, List.of(new ApiError("VALIDATION_ERROR", ex.getMessage(), ex.getField())));
    }

    /**
     * Handles a request its current state does not allow, e.g. running a job that has an active run or cancelling a finished run.
     *
     * @param ex the exception
     * @return {@code 409 Conflict} with status {@link ApiResponseStatus#INVALID_STATE} and code {@code "INVALID_STATE"}
     */
    @ExceptionHandler(InvalidJobStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiResponse<Void> handleInvalidJobState(InvalidJobStateException ex) {
        return error(ApiResponseStatus.INVALID_STATE, "INVALID_STATE", ex.getMessage());
    }

    /**
     * Handles a request to sort by a property that isn't sortable.
     *
     * @param ex the exception
     * @return {@code 400 Bad Request} with status {@link ApiResponseStatus#VALIDATION_ERROR} and code {@code "INVALID_REQUEST"}
     */
    @ExceptionHandler(InvalidSortException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleInvalidSort(InvalidSortException ex) {
        return error(ApiResponseStatus.VALIDATION_ERROR, "INVALID_REQUEST", ex.getMessage());
    }

    /**
     * Handles a request to sort a paged endpoint by a property the entity doesn't have, which Spring Data rejects when building the query.
     *
     * @param ex the exception
     * @return {@code 400 Bad Request} with status {@link ApiResponseStatus#VALIDATION_ERROR} and code {@code "INVALID_REQUEST"}
     */
    @ExceptionHandler(PropertyReferenceException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleUnknownProperty(PropertyReferenceException ex) {
        return error(ApiResponseStatus.VALIDATION_ERROR, "INVALID_REQUEST", "Cannot sort by '" + ex.getPropertyName() + "'");
    }

    /**
     * Handles a {@code filter} parameter that's malformed, names a non-filterable field, or pairs a field with an unsupported operator or value.
     *
     * @param ex the exception
     * @return {@code 400 Bad Request} with status {@link ApiResponseStatus#VALIDATION_ERROR} and code {@code "INVALID_REQUEST"}
     */
    @ExceptionHandler(InvalidFilterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleInvalidFilter(InvalidFilterException ex) {
        return error(ApiResponseStatus.VALIDATION_ERROR, "INVALID_REQUEST", ex.getMessage());
    }

    /**
     * Handles Bean Validation failures on a {@code @Valid} request body, reporting one {@link ApiError} per invalid field.
     *
     * @param ex the exception
     * @return {@code 400 Bad Request} with status {@link ApiResponseStatus#VALIDATION_ERROR} and one {@code "VALIDATION_ERROR"} error per invalid
     *     field
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleValidation(MethodArgumentNotValidException ex) {
        List<ApiError> errors = ex
            .getBindingResult()
            .getFieldErrors()
            .stream()
            .map(error -> new ApiError("VALIDATION_ERROR", message(error), error.getField()))
            .toList();

        return ApiResponse.error(ApiResponseStatus.VALIDATION_ERROR, errors);
    }

    /**
     * Catch-all for any exception not handled more specifically above.
     *
     * <p>An exception Spring MVC raises itself while processing the request — an unknown path, an unsupported HTTP method or content type, a missing
     * required parameter — implements {@link ErrorResponse} and already carries the right HTTP status; that status is kept and the request is logged
     * at debug level only, since it's the client's mistake. Anything else is a bug: it's logged with its stack trace and answered with a fixed
     * message, so internal details (class names, SQL, null-pointer text) never reach the client.
     *
     * @param ex the exception
     * @return the {@link ErrorResponse}'s own status for a Spring MVC request error, otherwise {@code 500 Internal Server Error} with status
     *     {@link ApiResponseStatus#INTERNAL_ERROR} and code {@code "INTERNAL_ERROR"}
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneric(Exception ex) {
        if (ex instanceof ErrorResponse errorResponse) {
            log.debug("Request rejected by Spring MVC: {}", ex.getMessage());

            return ResponseEntity.status(errorResponse.getStatusCode()).body(requestErrorBody(errorResponse));
        }

        log.error("Unhandled exception", ex);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(INTERNAL_ERROR_RESPONSE);
    }

    /**
     * Builds the error body for an exception Spring MVC raised itself. A {@code 404} gets the same body as the Gateway's unknown-route response;
     * other client errors use the exception's own detail message, which Spring writes for clients (e.g. "Method 'PUT' is not supported."); server
     * errors get the fixed internal-error body.
     *
     * @param errorResponse the exception, as an {@link ErrorResponse}
     * @return the error body matching the exception's status
     */
    private static ApiResponse<Void> requestErrorBody(ErrorResponse errorResponse) {
        HttpStatusCode status = errorResponse.getStatusCode();

        if (status.value() == HttpStatus.NOT_FOUND.value()) {
            return RESOURCE_NOT_FOUND_RESPONSE;
        }

        if (status.is4xxClientError()) {
            return error(ApiResponseStatus.VALIDATION_ERROR, "INVALID_REQUEST", errorResponse.getBody().getDetail());
        }

        return INTERNAL_ERROR_RESPONSE;
    }

    /**
     * Creates a failed response carrying a single error that isn't tied to a request field.
     *
     * @param status the category of the failure
     * @param code the specific error code
     * @param message the human-readable message
     * @return an {@link ApiResponse} with the given status and one {@link ApiError}
     */
    private static ApiResponse<Void> error(ApiResponseStatus status, String code, String message) {
        return ApiResponse.error(status, List.of(new ApiError(code, message, null)));
    }

    /**
     * Returns a field error's default message, falling back to a generic one if it has none.
     *
     * @param error the field error
     * @return the error's default message, or {@code "Invalid value"} if it has none
     */
    private static String message(FieldError error) {
        return error.getDefaultMessage() != null ? error.getDefaultMessage() : "Invalid value";
    }
}
