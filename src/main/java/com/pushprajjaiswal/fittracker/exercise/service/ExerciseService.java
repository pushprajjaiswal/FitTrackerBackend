package com.pushprajjaiswal.fittracker.exercise.service;

import com.pushprajjaiswal.fittracker.common.response.PageResponse;
import com.pushprajjaiswal.fittracker.exercise.dto.CreateExerciseRequest;
import com.pushprajjaiswal.fittracker.exercise.dto.ExerciseResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface ExerciseService {

    PageResponse<ExerciseResponse> search(String query, Pageable pageable);

    ExerciseResponse getById(UUID exerciseId);

    ExerciseResponse create(CreateExerciseRequest request);
}
