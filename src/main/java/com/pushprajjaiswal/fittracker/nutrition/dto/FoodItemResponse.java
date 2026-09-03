package com.pushprajjaiswal.fittracker.nutrition.dto;

import java.util.UUID;

public record FoodItemResponse(
        UUID id, String name, String serving, int kcal, int protein, int carbs, int fat) {
}
