package com.pushprajjaiswal.fittracker.workout.dto;

import java.util.UUID;

/**
 * {@code lastSessionLabel} is pre-formatted server-side (e.g. "42.5 kg × 8")
 * so every client renders the progressive-overload hint identically without
 * re-implementing the formatting rule.
 */
public record WorkoutSessionExerciseSummary(
        UUID exerciseId, String exerciseName, int targetSets, int targetReps, String lastSessionLabel) {
}
