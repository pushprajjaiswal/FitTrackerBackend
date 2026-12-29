package com.pushprajjaiswal.fittracker.exercise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pushprajjaiswal.fittracker.common.exception.ExerciseAlreadyExistsException;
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

        when(exerciseRepository.search("bench", null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(exercise), pageable, 1));
        when(exerciseMapper.toResponse(exercise)).thenReturn(response);

        PageResponse<ExerciseResponse> result = exerciseService.search("bench", null, null, pageable);

        assertThat(result.items()).containsExactly(response);
        assertThat(result.totalElements()).isEqualTo(1);
    }

    @Test
    void search_withBlankQuery_passesNullSoTheFilterIsIgnored() {
        Pageable pageable = PageRequest.of(0, 20);
        when(exerciseRepository.search(null, null, null, pageable)).thenReturn(new PageImpl<>(List.<Exercise>of()));

        PageResponse<ExerciseResponse> result = exerciseService.search("  ", null, "  ", pageable);

        assertThat(result.items()).isEmpty();
    }

    @Test
    void search_withMuscleGroupAndEquipment_passesBothFiltersThrough() {
        Pageable pageable = PageRequest.of(0, 20);
        when(exerciseRepository.search(null, MuscleGroup.BACK, "Barbell", pageable))
                .thenReturn(new PageImpl<>(List.<Exercise>of()));

        exerciseService.search(null, MuscleGroup.BACK, "Barbell", pageable);

        verify(exerciseRepository).search(null, MuscleGroup.BACK, "Barbell", pageable);
    }

    @Test
    void search_trimsWhitespaceAroundFilters() {
        Pageable pageable = PageRequest.of(0, 20);
        when(exerciseRepository.search("bench", null, "Cable", pageable))
                .thenReturn(new PageImpl<>(List.<Exercise>of()));

        exerciseService.search("  bench  ", null, "  Cable  ", pageable);

        verify(exerciseRepository).search("bench", null, "Cable", pageable);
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

        when(exerciseRepository.existsByNameIgnoreCase("Overhead press")).thenReturn(false);
        when(exerciseRepository.save(any(Exercise.class))).thenReturn(saved);
        when(exerciseMapper.toResponse(saved)).thenReturn(response);

        ExerciseResponse result = exerciseService.create(request);

        assertThat(result.name()).isEqualTo("Overhead press");
    }

    @Test
    void create_withAnAlreadyTakenName_throwsWithoutEverCallingSave() {
        CreateExerciseRequest request = new CreateExerciseRequest("Bench press", MuscleGroup.CHEST, null, null);
        when(exerciseRepository.existsByNameIgnoreCase("Bench press")).thenReturn(true);

        assertThatThrownBy(() -> exerciseService.create(request))
                .isInstanceOf(ExerciseAlreadyExistsException.class);

        verify(exerciseRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void create_whenTheUniqueConstraintFiresDespitePassingTheCheck_stillThrowsTheDomainException() {
        // Simulates the race: two concurrent requests both pass the
        // existsByNameIgnoreCase check before either has saved, so the
        // second save is the one that actually hits the database's unique
        // index. That must still surface as the same 409, not a raw 500.
        CreateExerciseRequest request = new CreateExerciseRequest("Deadlift", MuscleGroup.BACK, null, null);
        when(exerciseRepository.existsByNameIgnoreCase("Deadlift")).thenReturn(false);
        when(exerciseRepository.save(any(Exercise.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("duplicate key"));

        assertThatThrownBy(() -> exerciseService.create(request)).isInstanceOf(ExerciseAlreadyExistsException.class);
    }
}
