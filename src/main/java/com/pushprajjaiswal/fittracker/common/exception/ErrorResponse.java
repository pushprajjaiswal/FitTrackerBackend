package com.pushprajjaiswal.fittracker.common.exception;

import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;

/**
 * Standard envelope for every error response returned by the API.
 */
public record ErrorResponse(
        boolean success,
        int status,
        String message,
        String path,
        Instant timestamp,
        List<ValidationError> errors) {

    public record ValidationError(String field, String message) {
    }

    public static ErrorResponse of(HttpStatus status, String message, String path) {
        return new ErrorResponse(false, status.value(), message, path, Instant.now(), null);
    }

    public static ErrorResponse of(HttpStatus status, String message, String path, List<ValidationError> errors) {
        return new ErrorResponse(false, status.value(), message, path, Instant.now(), errors);
    }
}
