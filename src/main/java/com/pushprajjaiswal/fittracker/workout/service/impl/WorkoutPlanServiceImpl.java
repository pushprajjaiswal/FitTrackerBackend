package com.pushprajjaiswal.fittracker.workout.service.impl;

import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.exercise.entity.Exercise;
import com.pushprajjaiswal.fittracker.exercise.repository.ExerciseRepository;
import com.pushprajjaiswal.fittracker.workout.dto.ReplaceWorkoutPlanRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanDayExerciseRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanDayRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanResponse;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlan;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlanDay;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlanDayExercise;
import com.pushprajjaiswal.fittracker.workout.mapper.WorkoutPlanMapper;
import com.pushprajjaiswal.fittracker.workout.repository.WorkoutPlanRepository;
import com.pushprajjaiswal.fittracker.workout.service.WorkoutPlanService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkoutPlanServiceImpl implements WorkoutPlanService {

    private final WorkoutPlanRepository workoutPlanRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutPlanMapper workoutPlanMapper;

    @Override
    @Transactional(readOnly = true)
    public WorkoutPlanResponse getActivePlan(UUID userId) {
        WorkoutPlan plan = workoutPlanRepository
                .findByUserIdAndActiveTrue(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No active workout plan found."));

        return workoutPlanMapper.toResponse(plan);
    }

    /**
     * Wholesale replace: the mobile app edits a plan as a single unit (all
     * seven days at once), not day-by-day, so a full-replace PUT is the
     * correct shape here rather than a granular CRUD surface over
     * individual days/exercises that nothing calls today.
     */
    @Override
    @Transactional
    public WorkoutPlanResponse replaceActivePlan(UUID userId, ReplaceWorkoutPlanRequest request) {
        WorkoutPlan plan = workoutPlanRepository
                .findByUserIdAndActiveTrue(userId)
                .orElseGet(() -> WorkoutPlan.builder().userId(userId).active(true).build());

        plan.setName(request.name());
        plan.getDays().clear();

        for (WorkoutPlanDayRequest dayRequest : request.days()) {
            plan.getDays().add(buildDay(plan, dayRequest));
        }

        WorkoutPlan saved = workoutPlanRepository.save(plan);
        log.info("Replaced active workout plan {} for user {}", saved.getId(), userId);

        return workoutPlanMapper.toResponse(saved);
    }

    private WorkoutPlanDay buildDay(WorkoutPlan plan, WorkoutPlanDayRequest dayRequest) {
        WorkoutPlanDay day = WorkoutPlanDay.builder()
                .workoutPlan(plan)
                .dayOfWeek(dayRequest.dayOfWeek())
                .restDay(dayRequest.restDay())
                .label(dayRequest.label())
                .subLabel(dayRequest.subLabel())
                .build();

        int orderIndex = 0;
        for (WorkoutPlanDayExerciseRequest exerciseRequest : dayRequest.exercises()) {
            day.getExercises().add(buildDayExercise(day, exerciseRequest, orderIndex++));
        }

        return day;
    }

    private WorkoutPlanDayExercise buildDayExercise(
            WorkoutPlanDay day, WorkoutPlanDayExerciseRequest request, int orderIndex) {
        Exercise exercise = exerciseRepository
                .findById(request.exerciseId())
                .orElseThrow(() -> new ResourceNotFoundException("Exercise not found: " + request.exerciseId()));

        return WorkoutPlanDayExercise.builder()
                .workoutPlanDay(day)
                .exercise(exercise)
                .orderIndex(orderIndex)
                .targetSets(request.targetSets())
                .targetReps(request.targetReps())
                .startWeight(request.startWeight())
                .build();
    }
}
