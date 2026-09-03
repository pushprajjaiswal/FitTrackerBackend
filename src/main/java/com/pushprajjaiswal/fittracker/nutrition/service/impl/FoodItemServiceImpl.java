package com.pushprajjaiswal.fittracker.nutrition.service.impl;

import com.pushprajjaiswal.fittracker.common.response.PageResponse;
import com.pushprajjaiswal.fittracker.nutrition.dto.FoodItemResponse;
import com.pushprajjaiswal.fittracker.nutrition.entity.FoodItem;
import com.pushprajjaiswal.fittracker.nutrition.mapper.FoodItemMapper;
import com.pushprajjaiswal.fittracker.nutrition.repository.FoodItemRepository;
import com.pushprajjaiswal.fittracker.nutrition.service.FoodItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class FoodItemServiceImpl implements FoodItemService {

    private final FoodItemRepository foodItemRepository;
    private final FoodItemMapper foodItemMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FoodItemResponse> search(String query, Pageable pageable) {
        Page<FoodItem> page = StringUtils.hasText(query)
                ? foodItemRepository.findByNameContainingIgnoreCase(query, pageable)
                : foodItemRepository.findAll(pageable);

        return PageResponse.from(page.map(foodItemMapper::toResponse));
    }
}
