package com.pushprajjaiswal.fittracker.exercise.dto;

import com.pushprajjaiswal.fittracker.exercise.enums.MuscleGroup;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateExerciseRequest(
        @NotBlank(message = "Name is required") @Size(max = 255, message = "Name must not exceed 255 characters")
                String name,
        @NotNull(message = "Muscle group is required") MuscleGroup muscleGroup,
        @Size(max = 100, message = "Equipment must not exceed 100 characters") String equipment,
        @Size(max = 500, message = "Description must not exceed 500 characters") String description) {
}
