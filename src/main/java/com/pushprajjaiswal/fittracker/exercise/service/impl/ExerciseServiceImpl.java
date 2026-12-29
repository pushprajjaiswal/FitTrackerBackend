package com.pushprajjaiswal.fittracker.exercise.service.impl;

import com.pushprajjaiswal.fittracker.common.exception.ExerciseAlreadyExistsException;
import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.common.response.PageResponse;
import com.pushprajjaiswal.fittracker.exercise.dto.CreateExerciseRequest;
import com.pushprajjaiswal.fittracker.exercise.dto.ExerciseResponse;
import com.pushprajjaiswal.fittracker.exercise.entity.Exercise;
import com.pushprajjaiswal.fittracker.exercise.enums.MuscleGroup;
import com.pushprajjaiswal.fittracker.exercise.mapper.ExerciseMapper;
import com.pushprajjaiswal.fittracker.exercise.repository.ExerciseRepository;
import com.pushprajjaiswal.fittracker.exercise.service.ExerciseService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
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
    public PageResponse<ExerciseResponse> search(
            String query, MuscleGroup muscleGroup, String equipment, Pageable pageable) {
        Page<Exercise> page =
                exerciseRepository.search(blankToNull(query), muscleGroup, blankToNull(equipment), pageable);

        return PageResponse.from(page.map(exerciseMapper::toResponse));
    }

    /**
     * A filter the client sent as an empty string means "no filter", not
     * "match the empty string" - the query treats null as absent.
     */
    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    @Override
    @Transactional(readOnly = true)
    public ExerciseResponse getById(UUID exerciseId) {
        return exerciseMapper.toResponse(findExerciseOrThrow(exerciseId));
    }

    /**
     * The catalog's name uniqueness is enforced at the database level too
     * ({@code ux_exercises_name} in V3), and that is the check that
     * actually wins a race between two concurrent creates for the same
     * name. The {@code existsByNameIgnoreCase} check up front exists so the
     * *common* case - one request, an already-taken name - gets a clean 409
     * instead of hitting the constraint and surfacing as a 500. The
     * {@code catch} below is what turns the rare, race-condition case into
     * the same 409 rather than an unhandled
     * {@link DataIntegrityViolationException}.
     */
    @Override
    @Transactional
    public ExerciseResponse create(CreateExerciseRequest request) {
        if (exerciseRepository.existsByNameIgnoreCase(request.name())) {
            throw new ExerciseAlreadyExistsException(request.name());
        }

        Exercise exercise = Exercise.builder()
                .name(request.name())
                .muscleGroup(request.muscleGroup())
                .equipment(request.equipment())
                .description(request.description())
                .build();

        try {
            return exerciseMapper.toResponse(exerciseRepository.save(exercise));
        } catch (DataIntegrityViolationException ex) {
            throw new ExerciseAlreadyExistsException(request.name());
        }
    }

    private Exercise findExerciseOrThrow(UUID exerciseId) {
        return exerciseRepository
                .findById(exerciseId)
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found."));
    }
}
