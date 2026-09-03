package com.pushprajjaiswal.fittracker.workout.service;

import com.pushprajjaiswal.fittracker.exercise.dto.LastSessionResponse;
import com.pushprajjaiswal.fittracker.workout.dto.StartWorkoutSessionRequest;
import com.pushprajjaiswal.fittracker.workout.dto.UpdateSetLogRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutSessionResponse;
import java.util.UUID;

public interface WorkoutSessionService {

    WorkoutSessionResponse startOrResumeSession(UUID userId, StartWorkoutSessionRequest request);

    WorkoutSessionResponse getActiveSession(UUID userId);

    WorkoutSessionResponse getById(UUID userId, UUID sessionId);

    WorkoutSessionResponse finishSession(UUID userId, UUID sessionId);

    WorkoutSessionResponse updateSetLog(UUID userId, UUID sessionId, UUID setLogId, UpdateSetLogRequest request);

    LastSessionResponse getLastSession(UUID userId, UUID exerciseId);
}
