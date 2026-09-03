package com.pushprajjaiswal.fittracker.exercise.service.impl;

import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.common.response.PageResponse;
import com.pushprajjaiswal.fittracker.exercise.dto.CreateExerciseRequest;
import com.pushprajjaiswal.fittracker.exercise.dto.ExerciseResponse;
import com.pushprajjaiswal.fittracker.exercise.entity.Exercise;
import com.pushprajjaiswal.fittracker.exercise.mapper.ExerciseMapper;
import com.pushprajjaiswal.fittracker.exercise.repository.ExerciseRepository;
import com.pushprajjaiswal.fittracker.exercise.service.ExerciseService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ExerciseServiceImpl implements ExerciseService {

    private final ExerciseRepository exerciseRepository;
    private final ExerciseMapper exerciseMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ExerciseResponse> search(String query, Pageable pageable) {
        Page<Exercise> page = StringUtils.hasText(query)
                ? exerciseRepository.findByNameContainingIgnoreCase(query, pageable)
                : exerciseRepository.findAll(pageable);

        return PageResponse.from(page.map(exerciseMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public ExerciseResponse getById(UUID exerciseId) {
        return exerciseMapper.toResponse(findExerciseOrThrow(exerciseId));
    }

    @Override
    @Transactional
    public ExerciseResponse create(CreateExerciseRequest request) {
        Exercise exercise = Exercise.builder()
                .name(request.name())
                .muscleGroup(request.muscleGroup())
                .equipment(request.equipment())
                .description(request.description())
                .build();

        return exerciseMapper.toResponse(exerciseRepository.save(exercise));
    }

    private Exercise findExerciseOrThrow(UUID exerciseId) {
        return exerciseRepository
                .findById(exerciseId)
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found."));
    }
}
