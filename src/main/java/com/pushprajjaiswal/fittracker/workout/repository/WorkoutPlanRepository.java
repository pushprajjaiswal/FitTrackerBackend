package com.pushprajjaiswal.fittracker.workout.repository;

import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlan;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkoutPlanRepository extends JpaRepository<WorkoutPlan, UUID> {

    Optional<WorkoutPlan> findByUserIdAndActiveTrue(UUID userId);
}
