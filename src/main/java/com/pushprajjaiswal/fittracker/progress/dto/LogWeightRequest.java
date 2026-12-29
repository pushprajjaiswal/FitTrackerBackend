package com.pushprajjaiswal.fittracker.progress.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Logging the same {@code loggedOn} twice updates that day's reading rather
 * than adding a second one - see {@code WeightLogServiceImpl}.
 */
public record LogWeightRequest(
        @NotNull(message = "loggedOn is required") LocalDate loggedOn,
        @NotNull(message = "weightKg is required")
                @DecimalMin(value = "20.0", message = "Weight must be at least 20 kg")
                @DecimalMax(value = "500.0", message = "Weight must not exceed 500 kg")
                BigDecimal weightKg,
        @Size(max = 255, message = "Note must not exceed 255 characters") String note) {
}
