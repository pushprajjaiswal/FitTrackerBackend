package com.pushprajjaiswal.fittracker.dashboard.dto;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Everything the home screen needs for one day, in one request. The mobile
 * app opens on this screen, so the alternative is five or six round trips on
 * a cold start over a phone connection.
 *
 * <p>Grouped by domain rather than flattened, so a client can bind each card
 * to its own section and new fields can land in one group without disturbing
 * the others.
 */
public record DashboardResponse(
        LocalDate date, Nutrition nutrition, Workout workout, Weight weight, Water water) {

    /**
     * Totals over everything logged on {@code date}. Zeros mean "nothing
     * logged", which is a real answer - the client shows an empty ring, not
     * a spinner.
     */
    public record Nutrition(long kcal, long protein, long carbs, long fat, long itemCount) {
    }

    /**
     * @param planDayLabel     from the active plan's entry for this weekday; null if no plan
     * @param restDay          true when the plan marks this weekday as rest
     * @param activeSessionId  set only while a session is in progress
     * @param completedToday   a session was finished on this date
     * @param sessionsLast7Days rolling count, not calendar week
     * @param currentStreakDays consecutive days ending today (or yesterday) with a completed workout
     */
    public record Workout(
            DayOfWeek dayOfWeek,
            String planDayLabel,
            boolean restDay,
            UUID activeSessionId,
            boolean completedToday,
            long sessionsLast7Days,
            int currentStreakDays) {
    }

    /**
     * @param change30Days latest minus the earliest reading in the previous 30 days; null if
     *                     there is nothing to compare against
     */
    public record Weight(BigDecimal latestWeightKg, LocalDate latestLoggedOn, BigDecimal change30Days) {
    }

    /** @param progressPercent capped at 100, matching the water endpoints */
    public record Water(long totalMl, int goalMl, int progressPercent, boolean goalReached) {
    }
}
