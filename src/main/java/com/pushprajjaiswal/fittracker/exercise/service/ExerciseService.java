package com.pushprajjaiswal.fittracker.exercise.service;

import com.pushprajjaiswal.fittracker.common.response.PageResponse;
import com.pushprajjaiswal.fittracker.exercise.dto.CreateExerciseRequest;
import com.pushprajjaiswal.fittracker.exercise.dto.ExerciseResponse;
import com.pushprajjaiswal.fittracker.exercise.enums.MuscleGroup;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface ExerciseService {

    /**
     * Every filter is optional and they combine with AND. Passing all nulls
     * returns the whole catalog.
     */
    PageResponse<ExerciseResponse> search(
            String query, MuscleGroup muscleGroup, String equipment, Pageable pageable);

    ExerciseResponse getById(UUID exerciseId);

    ExerciseResponse create(CreateExerciseRequest request);
}
