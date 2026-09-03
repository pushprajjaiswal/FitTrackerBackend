package com.pushprajjaiswal.fittracker.nutrition.service;

import com.pushprajjaiswal.fittracker.common.response.PageResponse;
import com.pushprajjaiswal.fittracker.nutrition.dto.FoodItemResponse;
import org.springframework.data.domain.Pageable;

public interface FoodItemService {

    PageResponse<FoodItemResponse> search(String query, Pageable pageable);
}
