package com.pushprajjaiswal.fittracker.workout.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record StartWorkoutSessionRequest(
        @NotNull(message = "Workout plan day id is required") UUID workoutPlanDayId) {
}
