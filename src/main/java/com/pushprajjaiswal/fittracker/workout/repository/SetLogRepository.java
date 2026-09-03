package com.pushprajjaiswal.fittracker.workout.repository;

import com.pushprajjaiswal.fittracker.workout.entity.SetLog;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SetLogRepository extends JpaRepository<SetLog, UUID> {

    /**
     * Most recent completed set for this exercise, scoped to the sessions
     * owned by this user - the data source for progressive-overload hints.
     */
    Optional<SetLog> findFirstByExercise_IdAndWorkoutSession_UserIdAndCompletedTrueOrderByLoggedAtDesc(
            UUID exerciseId, UUID userId);

    /**
     * Same lookup, excluding one session. Used while rendering an in-progress
     * session's "last time" hint so that sets the user just logged *this*
     * session are never mistaken for their own history.
     */
    Optional<SetLog>
            findFirstByExercise_IdAndWorkoutSession_UserIdAndWorkoutSession_IdNotAndCompletedTrueOrderByLoggedAtDesc(
                    UUID exerciseId, UUID userId, UUID excludedSessionId);
}
