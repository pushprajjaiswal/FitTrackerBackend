package com.pushprajjaiswal.fittracker.common.exception;

import org.springframework.http.HttpStatus;

/**
 * A request the client could have got right - a nonsensical date range, a
 * value outside what the domain allows. Distinct from bean-validation
 * failures, which {@code GlobalExceptionHandler} already turns into 400s
 * with per-field detail.
 */
public class BadRequestException extends ApiException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
