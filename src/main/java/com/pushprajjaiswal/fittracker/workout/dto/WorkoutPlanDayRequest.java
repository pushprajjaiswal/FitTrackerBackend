package com.pushprajjaiswal.fittracker.workout.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.util.List;

public record WorkoutPlanDayRequest(
        @NotNull(message = "Day of week is required") DayOfWeek dayOfWeek,
        boolean restDay,
        String label,
        String subLabel,
        @Valid List<WorkoutPlanDayExerciseRequest> exercises) {

    public WorkoutPlanDayRequest {
        exercises = exercises == null ? List.of() : exercises;
    }
}
