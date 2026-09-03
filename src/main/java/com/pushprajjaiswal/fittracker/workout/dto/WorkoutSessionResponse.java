package com.pushprajjaiswal.fittracker.workout.dto;

import com.pushprajjaiswal.fittracker.workout.enums.WorkoutSessionStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record WorkoutSessionResponse(
        UUID id,
        String dayLabel,
        WorkoutSessionStatus status,
        Instant startedAt,
        Instant finishedAt,
        List<WorkoutSessionExerciseSummary> exercises,
        List<SetLogResponse> setLogs) {
}
