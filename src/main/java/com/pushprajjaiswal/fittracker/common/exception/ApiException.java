package com.pushprajjaiswal.fittracker.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base type for all exceptions that should be translated into a structured
 * {@link ErrorResponse} by {@link GlobalExceptionHandler}. Concrete
 * subclasses pin down the HTTP status that maps to a specific failure.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
