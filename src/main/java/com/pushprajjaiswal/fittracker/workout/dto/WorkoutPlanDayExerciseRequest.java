package com.pushprajjaiswal.fittracker.workout.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record WorkoutPlanDayExerciseRequest(
        @NotNull(message = "Exercise id is required") UUID exerciseId,
        @Min(value = 1, message = "Target sets must be at least 1") int targetSets,
        @Min(value = 1, message = "Target reps must be at least 1") int targetReps,
        @NotNull(message = "Start weight is required")
                @DecimalMin(value = "0", message = "Start weight cannot be negative")
                BigDecimal startWeight) {
}
