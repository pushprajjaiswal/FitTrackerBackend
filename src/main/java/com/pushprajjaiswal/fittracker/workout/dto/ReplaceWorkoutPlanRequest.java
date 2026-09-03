package com.pushprajjaiswal.fittracker.workout.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ReplaceWorkoutPlanRequest(
        @NotBlank(message = "Plan name is required") @Size(max = 255) String name,
        @NotEmpty(message = "At least one day is required") @Valid List<WorkoutPlanDayRequest> days) {
}
