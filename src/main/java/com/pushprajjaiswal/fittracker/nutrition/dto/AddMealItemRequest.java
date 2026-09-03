package com.pushprajjaiswal.fittracker.nutrition.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AddMealItemRequest(@NotNull(message = "Food item id is required") UUID foodItemId) {
}
