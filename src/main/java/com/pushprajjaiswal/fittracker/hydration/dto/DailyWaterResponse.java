package com.pushprajjaiswal.fittracker.hydration.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * A day's hydration: what was drunk, the target, and how far along it is.
 *
 * @param progressPercent capped at 100 so a progress ring never overflows;
 *                        {@code totalMl} still reports the true amount
 */
public record DailyWaterResponse(
        LocalDate date,
        long totalMl,
        int goalMl,
        int progressPercent,
        boolean goalReached,
        List<WaterLogResponse> entries) {
}
