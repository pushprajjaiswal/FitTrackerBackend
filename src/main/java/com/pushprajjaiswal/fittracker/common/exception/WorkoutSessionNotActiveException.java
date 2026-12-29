package com.pushprajjaiswal.fittracker.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a caller tries to finish a session or edit a set log on a
 * session that is not {@code ACTIVE}. 409, not 400: the request itself is
 * well-formed, it is the current state of the session that makes it
 * invalid - the same distinction {@link EmailAlreadyExistsException} draws
 * for a taken email.
 */
public class WorkoutSessionNotActiveException extends ApiException {

    public WorkoutSessionNotActiveException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
