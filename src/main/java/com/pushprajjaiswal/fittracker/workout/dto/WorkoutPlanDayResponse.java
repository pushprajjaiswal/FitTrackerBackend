package com.pushprajjaiswal.fittracker.workout.dto;

import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

public record WorkoutPlanDayResponse(
        UUID id,
        DayOfWeek dayOfWeek,
        boolean restDay,
        String label,
        String subLabel,
        List<WorkoutPlanDayExerciseResponse> exercises) {
}
