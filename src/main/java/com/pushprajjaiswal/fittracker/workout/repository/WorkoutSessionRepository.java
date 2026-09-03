package com.pushprajjaiswal.fittracker.workout.repository;

import com.pushprajjaiswal.fittracker.workout.entity.WorkoutSession;
import com.pushprajjaiswal.fittracker.workout.enums.WorkoutSessionStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WorkoutSessionRepository extends JpaRepository<WorkoutSession, UUID> {

    Optional<WorkoutSession> findByUserIdAndStatus(UUID userId, WorkoutSessionStatus status);

    @Query("SELECT s FROM WorkoutSession s "
            + "LEFT JOIN FETCH s.setLogs sl "
            + "LEFT JOIN FETCH sl.exercise "
            + "WHERE s.id = :id")
    Optional<WorkoutSession> findByIdWithSetLogs(UUID id);
}
