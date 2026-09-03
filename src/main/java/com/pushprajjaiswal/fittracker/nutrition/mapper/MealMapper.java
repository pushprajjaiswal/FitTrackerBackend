package com.pushprajjaiswal.fittracker.nutrition.mapper;

import com.pushprajjaiswal.fittracker.nutrition.dto.MealItemResponse;
import com.pushprajjaiswal.fittracker.nutrition.dto.MealResponse;
import com.pushprajjaiswal.fittracker.nutrition.entity.Meal;
import com.pushprajjaiswal.fittracker.nutrition.entity.MealItem;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MealMapper {

    MealResponse toResponse(Meal meal);

    MealItemResponse toResponse(MealItem mealItem);
}
