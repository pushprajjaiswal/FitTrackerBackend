package com.pushprajjaiswal.fittracker.nutrition.mapper;

import com.pushprajjaiswal.fittracker.nutrition.dto.FoodItemResponse;
import com.pushprajjaiswal.fittracker.nutrition.entity.FoodItem;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface FoodItemMapper {

    FoodItemResponse toResponse(FoodItem foodItem);
}
