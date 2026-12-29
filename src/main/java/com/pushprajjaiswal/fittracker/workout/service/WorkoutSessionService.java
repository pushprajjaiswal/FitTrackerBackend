package com.pushprajjaiswal.fittracker.workout.service;

import com.pushprajjaiswal.fittracker.common.response.PageResponse;
import com.pushprajjaiswal.fittracker.exercise.dto.LastSessionResponse;
import com.pushprajjaiswal.fittracker.workout.dto.StartWorkoutSessionRequest;
import com.pushprajjaiswal.fittracker.workout.dto.UpdateSetLogRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutSessionResponse;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutSessionSummaryResponse;
import com.pushprajjaiswal.fittracker.workout.enums.WorkoutSessionStatus;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface WorkoutSessionService {

    WorkoutSessionResponse startOrResumeSession(UUID userId, StartWorkoutSessionRequest request);

    /**
     * This user's session history, newest first. Every filter is optional:
     * a null {@code status} means all statuses, and a null date bound means
     * unbounded on that side.
     */
    PageResponse<WorkoutSessionSummaryResponse> getHistory(
            UUID userId, WorkoutSessionStatus status, LocalDate from, LocalDate to, Pageable pageable);

    WorkoutSessionResponse getActiveSession(UUID userId);

    WorkoutSessionResponse getById(UUID userId, UUID sessionId);

    WorkoutSessionResponse finishSession(UUID userId, UUID sessionId);

    /**
     * Ends the session as {@code ABANDONED} rather than {@code COMPLETED} -
     * for a workout the user started but is walking away from, not
     * finishing. Only valid on an {@code ACTIVE} session, the same rule
     * {@link #finishSession} enforces.
     */
    WorkoutSessionResponse cancelSession(UUID userId, UUID sessionId);

    WorkoutSessionResponse updateSetLog(UUID userId, UUID sessionId, UUID setLogId, UpdateSetLogRequest request);

    LastSessionResponse getLastSession(UUID userId, UUID exerciseId);
}
