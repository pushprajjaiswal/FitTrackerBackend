package com.pushprajjaiswal.fittracker.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.common.response.PageResponse;
import com.pushprajjaiswal.fittracker.exercise.dto.CreateExerciseRequest;
import com.pushprajjaiswal.fittracker.exercise.dto.ExerciseResponse;
import com.pushprajjaiswal.fittracker.exercise.entity.Exercise;
import com.pushprajjaiswal.fittracker.exercise.enums.MuscleGroup;
import com.pushprajjaiswal.fittracker.exercise.mapper.ExerciseMapper;
import com.pushprajjaiswal.fittracker.exercise.repository.ExerciseRepository;
import com.pushprajjaiswal.fittracker.exercise.service.impl.ExerciseServiceImpl;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ExerciseServiceImplTest {

    @Mock
    private ExerciseRepository exerciseRepository;

    @Mock
    private ExerciseMapper exerciseMapper;

    private ExerciseServiceImpl exerciseService;

    @BeforeEach
    void setUp() {
        exerciseService = new ExerciseServiceImpl(exerciseRepository, exerciseMapper);
    }

    @Test
    void search_withQuery_delegatesToNameSearch() {
        Exercise exercise = Exercise.builder()
                .id(UUID.randomUUID())
                .name("Bench press")
                .muscleGroup(MuscleGroup.CHEST)
                .build();
        Pageable pageable = PageRequest.of(0, 20);
        ExerciseResponse response =
                new ExerciseResponse(exercise.getId(), "Bench press", MuscleGroup.CHEST, null, null);

        when(exerciseRepository.findByNameContainingIgnoreCase("bench", pageable))
                .thenReturn(new PageImpl<>(List.of(exercise), pageable, 1));
        when(exerciseMapper.toResponse(exercise)).thenReturn(response);

        PageResponse<ExerciseResponse> result = exerciseService.search("bench", pageable);

        assertThat(result.items()).containsExactly(response);
        assertThat(result.totalElements()).isEqualTo(1);
    }

    @Test
    void search_withBlankQuery_returnsAllExercises() {
        Pageable pageable = PageRequest.of(0, 20);
        when(exerciseRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.<Exercise>of()));

        PageResponse<ExerciseResponse> result = exerciseService.search("  ", pageable);

        assertThat(result.items()).isEmpty();
    }

    @Test
    void getById_withUnknownId_throwsResourceNotFoundException() {
        UUID exerciseId = UUID.randomUUID();
        when(exerciseRepository.findById(exerciseId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> exerciseService.getById(exerciseId)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void create_buildsExerciseFromRequest() {
        CreateExerciseRequest request =
                new CreateExerciseRequest("Overhead press", MuscleGroup.SHOULDERS, "Barbell", null);
        Exercise saved = Exercise.builder()
                .id(UUID.randomUUID())
                .name("Overhead press")
                .muscleGroup(MuscleGroup.SHOULDERS)
                .equipment("Barbell")
                .build();
        ExerciseResponse response =
                new ExerciseResponse(saved.getId(), "Overhead press", MuscleGroup.SHOULDERS, "Barbell", null);

        when(exerciseRepository.save(any(Exercise.class))).thenReturn(saved);
        when(exerciseMapper.toResponse(saved)).thenReturn(response);

        ExerciseResponse result = exerciseService.create(request);

        assertThat(result.name()).isEqualTo("Overhead press");
    }
}
