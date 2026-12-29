package com.pushprajjaiswal.fittracker.hydration.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UpdateWaterGoalRequest(
        @Min(value = 500, message = "Daily goal must be at least 500 ml")
                @Max(value = 20000, message = "Daily goal must not exceed 20000 ml")
                int dailyGoalMl) {
}
