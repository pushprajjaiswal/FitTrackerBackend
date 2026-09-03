package com.pushprajjaiswal.fittracker.nutrition.service;

import com.pushprajjaiswal.fittracker.nutrition.dto.AddMealItemRequest;
import com.pushprajjaiswal.fittracker.nutrition.dto.CopyMealsRequest;
import com.pushprajjaiswal.fittracker.nutrition.dto.MealResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface MealService {

    List<MealResponse> getMealsForDate(UUID userId, LocalDate date);

    MealResponse addItem(UUID userId, UUID mealId, AddMealItemRequest request);

    void removeItem(UUID userId, UUID mealItemId);

    List<MealResponse> copyMeals(UUID userId, CopyMealsRequest request);
}
