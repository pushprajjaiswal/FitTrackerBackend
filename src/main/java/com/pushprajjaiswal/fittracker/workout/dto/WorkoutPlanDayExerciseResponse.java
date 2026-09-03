package com.pushprajjaiswal.fittracker.workout.dto;

import com.pushprajjaiswal.fittracker.exercise.dto.ExerciseResponse;
import java.math.BigDecimal;
import java.util.UUID;

public record WorkoutPlanDayExerciseResponse(
        UUID id, ExerciseResponse exercise, int orderIndex, int targetSets, int targetReps, BigDecimal startWeight) {
}
