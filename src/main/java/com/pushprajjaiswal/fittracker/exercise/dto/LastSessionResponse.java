package com.pushprajjaiswal.fittracker.exercise.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * {@code null} fields mean the current user has never logged a completed set
 * for this exercise yet - the client falls back to the plan's configured
 * starting weight/reps instead of a "last time" hint.
 */
public record LastSessionResponse(BigDecimal weight, Integer reps, Instant loggedAt) {

    public static LastSessionResponse empty() {
        return new LastSessionResponse(null, null, null);
    }
}
