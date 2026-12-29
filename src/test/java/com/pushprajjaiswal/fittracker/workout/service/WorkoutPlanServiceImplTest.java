package com.pushprajjaiswal.fittracker.workout.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.exercise.entity.Exercise;
import com.pushprajjaiswal.fittracker.exercise.enums.MuscleGroup;
import com.pushprajjaiswal.fittracker.exercise.repository.ExerciseRepository;
import com.pushprajjaiswal.fittracker.workout.dto.ReplaceWorkoutPlanRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanDayExerciseRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanDayRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanResponse;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlan;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlanDay;
import com.pushprajjaiswal.fittracker.workout.mapper.WorkoutPlanMapper;
import com.pushprajjaiswal.fittracker.workout.repository.WorkoutPlanRepository;
import com.pushprajjaiswal.fittracker.workout.service.impl.WorkoutPlanServiceImpl;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@code WorkoutPlanMapper} is mocked throughout, so these tests do not
 * prove the final response DTO is in order - they prove the *service*
 * hands the mapper a {@code WorkoutPlan} whose {@code days} are already
 * sorted, by capturing that argument. Whether MapStruct then copies list
 * order faithfully is a separate, much lower-risk concern.
 */
@ExtendWith(MockitoExtension.class)
class WorkoutPlanServiceImplTest {

    @Mock
    private WorkoutPlanRepository workoutPlanRepository;

    @Mock
    private ExerciseRepository exerciseRepository;

    @Mock
    private WorkoutPlanMapper workoutPlanMapper;

    private WorkoutPlanServiceImpl workoutPlanService;

    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        workoutPlanService = new WorkoutPlanServiceImpl(workoutPlanRepository, exerciseRepository, workoutPlanMapper);
    }

    private WorkoutPlanDay dayFor(DayOfWeek dayOfWeek) {
        return WorkoutPlanDay.builder().id(UUID.randomUUID()).dayOfWeek(dayOfWeek).build();
    }

    private List<DayOfWeek> capturedDayOrder() {
        ArgumentCaptor<WorkoutPlan> captor = ArgumentCaptor.forClass(WorkoutPlan.class);
        org.mockito.Mockito.verify(workoutPlanMapper).toResponse(captor.capture());
        return captor.getValue().getDays().stream().map(WorkoutPlanDay::getDayOfWeek).toList();
    }

    @Test
    void getActivePlan_returnsDaysInCalendarOrderRegardlessOfHowTheyWereStored() {
        WorkoutPlan plan = WorkoutPlan.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .days(new ArrayList<>(List.of(
                        dayFor(DayOfWeek.FRIDAY), dayFor(DayOfWeek.MONDAY), dayFor(DayOfWeek.WEDNESDAY))))
                .build();

        when(workoutPlanRepository.findByUserIdAndActiveTrue(userId)).thenReturn(Optional.of(plan));
        when(workoutPlanMapper.toResponse(any(WorkoutPlan.class)))
                .thenReturn(new WorkoutPlanResponse(plan.getId(), "Plan", List.of()));

        workoutPlanService.getActivePlan(userId);

        assertThat(capturedDayOrder()).containsExactly(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY);
    }

    @Test
    void getActivePlan_withNoPlan_throwsResourceNotFoundException() {
        when(workoutPlanRepository.findByUserIdAndActiveTrue(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workoutPlanService.getActivePlan(userId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void replaceActivePlan_returnsDaysInCalendarOrderEvenWhenSubmittedOutOfOrder() {
        Exercise exercise = Exercise.builder()
                .id(UUID.randomUUID())
                .name("Bench press")
                .muscleGroup(MuscleGroup.CHEST)
                .build();
        WorkoutPlanDayExerciseRequest exerciseRequest =
                new WorkoutPlanDayExerciseRequest(exercise.getId(), 3, 10, new BigDecimal("60"));

        // Client submits Sunday first, Tuesday second - the reverse of calendar order.
        ReplaceWorkoutPlanRequest request = new ReplaceWorkoutPlanRequest(
                "Plan",
                List.of(
                        new WorkoutPlanDayRequest(DayOfWeek.SUNDAY, false, "Rest", null, List.of()),
                        new WorkoutPlanDayRequest(DayOfWeek.TUESDAY, false, "Legs", null, List.of(exerciseRequest))));

        when(workoutPlanRepository.findByUserIdAndActiveTrue(userId)).thenReturn(Optional.empty());
        when(exerciseRepository.findById(exercise.getId())).thenReturn(Optional.of(exercise));
        when(workoutPlanRepository.save(any(WorkoutPlan.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(workoutPlanMapper.toResponse(any(WorkoutPlan.class)))
                .thenReturn(new WorkoutPlanResponse(UUID.randomUUID(), "Plan", List.of()));

        workoutPlanService.replaceActivePlan(userId, request);

        assertThat(capturedDayOrder()).containsExactly(DayOfWeek.TUESDAY, DayOfWeek.SUNDAY);
    }
}
