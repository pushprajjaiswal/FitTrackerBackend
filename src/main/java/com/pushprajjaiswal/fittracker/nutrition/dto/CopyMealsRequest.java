package com.pushprajjaiswal.fittracker.nutrition.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CopyMealsRequest(
        @NotNull(message = "fromDate is required") LocalDate fromDate,
        @NotNull(message = "toDate is required") LocalDate toDate) {
}
