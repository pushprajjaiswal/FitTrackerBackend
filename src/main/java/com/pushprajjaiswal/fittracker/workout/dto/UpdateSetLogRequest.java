package com.pushprajjaiswal.fittracker.workout.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;

/**
 * Every field is optional - this is a partial update. The mobile app calls
 * this once per stepper tap (weight or reps) and once per checkmark tap
 * (completed), so forcing a full payload on every call would be needless
 * round-trip chatter.
 */
public record UpdateSetLogRequest(
        @DecimalMin(value = "0", message = "Weight cannot be negative") BigDecimal weight,
        @Min(value = 0, message = "Reps cannot be negative") Integer reps,
        Boolean completed) {
}
