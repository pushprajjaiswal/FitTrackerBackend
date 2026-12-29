package com.pushprajjaiswal.fittracker.hydration.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;

/**
 * @param loggedOn the day the drink belongs to; defaults to today when null
 * @param amountMl a single serving - the cap rejects a slipped decimal point,
 *                 not a genuinely large drink
 */
public record AddWaterRequest(
        LocalDate loggedOn,
        @Min(value = 1, message = "Amount must be at least 1 ml")
                @Max(value = 5000, message = "A single entry must not exceed 5000 ml")
                int amountMl) {
}
