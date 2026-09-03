package com.pushprajjaiswal.fittracker.nutrition.dto;

import java.util.UUID;

public record MealItemResponse(
        UUID id, String name, String serving, int kcal, int protein, int carbs, int fat) {
}
