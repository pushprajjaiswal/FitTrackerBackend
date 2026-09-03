package com.pushprajjaiswal.fittracker.nutrition.dto;

import com.pushprajjaiswal.fittracker.nutrition.enums.MealType;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record MealResponse(
        UUID id, LocalDate date, MealType mealType, List<MealItemResponse> items) {
}
