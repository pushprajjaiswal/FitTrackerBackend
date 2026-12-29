package com.pushprajjaiswal.fittracker.progress.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Summary of a weight range, for the dashboard's "current weight" tile and
 * trend arrow. Every field is null when the user has logged nothing in the
 * window - the client shows a "start tracking" prompt rather than a zero,
 * the same convention as {@code LastSessionResponse}.
 *
 * @param change latest minus earliest; negative means weight lost
 */
public record WeightTrendResponse(
        BigDecimal latestWeightKg,
        LocalDate latestLoggedOn,
        BigDecimal earliestWeightKg,
        LocalDate earliestLoggedOn,
        BigDecimal change,
        BigDecimal minWeightKg,
        BigDecimal maxWeightKg,
        int entryCount) {

    public static WeightTrendResponse empty() {
        return new WeightTrendResponse(null, null, null, null, null, null, null, 0);
    }
}
