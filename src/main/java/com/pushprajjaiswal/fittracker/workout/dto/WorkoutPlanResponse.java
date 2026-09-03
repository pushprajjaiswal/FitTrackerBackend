package com.pushprajjaiswal.fittracker.workout.dto;

import java.util.List;
import java.util.UUID;

public record WorkoutPlanResponse(UUID id, String name, List<WorkoutPlanDayResponse> days) {
}
