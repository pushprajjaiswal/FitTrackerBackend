package com.pushprajjaiswal.fittracker.workout.service;

import com.pushprajjaiswal.fittracker.workout.dto.ReplaceWorkoutPlanRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanResponse;
import java.util.UUID;

public interface WorkoutPlanService {

    WorkoutPlanResponse getActivePlan(UUID userId);

    WorkoutPlanResponse replaceActivePlan(UUID userId, ReplaceWorkoutPlanRequest request);
}
