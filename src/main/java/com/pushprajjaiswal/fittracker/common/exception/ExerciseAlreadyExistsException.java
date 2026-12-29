package com.pushprajjaiswal.fittracker.common.exception;

import org.springframework.http.HttpStatus;

public class ExerciseAlreadyExistsException extends ApiException {

    public ExerciseAlreadyExistsException(String name) {
        super(HttpStatus.CONFLICT, "An exercise named '" + name + "' already exists.");
    }
}
