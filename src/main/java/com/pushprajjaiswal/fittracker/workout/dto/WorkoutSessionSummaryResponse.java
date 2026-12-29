package com.pushprajjaiswal.fittracker.workout.dto;

import com.pushprajjaiswal.fittracker.workout.enums.WorkoutSessionStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * One row of workout history. Deliberately carries counts and totals rather
 * than the sessions's {@code setLogs} - a history screen shows twenty
 * sessions at once, and shipping every set of every one of them would be
 * both a large payload and a per-row query. Fetch the full session from
 * {@code GET /workout-sessions/{id}} when the user opens one.
 *
 * @param durationSeconds null while a session is still ACTIVE
 * @param totalVolume     sum of {@code weight × reps} over completed sets only
 */
public record WorkoutSessionSummaryResponse(
        UUID id,
        String dayLabel,
        WorkoutSessionStatus status,
        Instant startedAt,
        Instant finishedAt,
        Long durationSeconds,
        long exerciseCount,
        long totalSets,
        long completedSets,
        BigDecimal totalVolume) {
}
