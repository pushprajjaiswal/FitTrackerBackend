package com.pushprajjaiswal.fittracker.workout.mapper;

import com.pushprajjaiswal.fittracker.exercise.mapper.ExerciseMapper;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanDayExerciseResponse;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanDayResponse;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanResponse;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlan;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlanDay;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlanDayExercise;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring", uses = ExerciseMapper.class)
public interface WorkoutPlanMapper {

    WorkoutPlanResponse toResponse(WorkoutPlan plan);

    WorkoutPlanDayResponse toResponse(WorkoutPlanDay day);

    WorkoutPlanDayExerciseResponse toResponse(WorkoutPlanDayExercise dayExercise);
}
