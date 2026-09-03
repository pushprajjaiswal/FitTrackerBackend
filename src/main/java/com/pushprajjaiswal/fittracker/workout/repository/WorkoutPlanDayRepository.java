package com.pushprajjaiswal.fittracker.workout.repository;

import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlanDay;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WorkoutPlanDayRepository extends JpaRepository<WorkoutPlanDay, UUID> {

    @Query("SELECT d FROM WorkoutPlanDay d "
            + "LEFT JOIN FETCH d.exercises de "
            + "LEFT JOIN FETCH de.exercise "
            + "WHERE d.id = :id")
    Optional<WorkoutPlanDay> findByIdWithExercises(UUID id);
}
