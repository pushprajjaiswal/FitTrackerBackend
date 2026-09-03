package com.pushprajjaiswal.fittracker.exercise.dto;

import com.pushprajjaiswal.fittracker.exercise.enums.MuscleGroup;
import java.util.UUID;

public record ExerciseResponse(
        UUID id, String name, MuscleGroup muscleGroup, String equipment, String description) {
}
