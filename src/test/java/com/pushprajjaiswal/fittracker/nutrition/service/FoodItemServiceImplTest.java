package com.pushprajjaiswal.fittracker.nutrition.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.pushprajjaiswal.fittracker.common.response.PageResponse;
import com.pushprajjaiswal.fittracker.nutrition.dto.FoodItemResponse;
import com.pushprajjaiswal.fittracker.nutrition.entity.FoodItem;
import com.pushprajjaiswal.fittracker.nutrition.mapper.FoodItemMapper;
import com.pushprajjaiswal.fittracker.nutrition.repository.FoodItemRepository;
import com.pushprajjaiswal.fittracker.nutrition.service.impl.FoodItemServiceImpl;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class FoodItemServiceImplTest {

    @Mock
    private FoodItemRepository foodItemRepository;

    @Mock
    private FoodItemMapper foodItemMapper;

    private FoodItemServiceImpl foodItemService;

    @BeforeEach
    void setUp() {
        foodItemService = new FoodItemServiceImpl(foodItemRepository, foodItemMapper);
    }

    @Test
    void search_withQuery_delegatesToNameSearch() {
        FoodItem foodItem = FoodItem.builder()
                .id(UUID.randomUUID())
                .name("Rolled oats")
                .serving("100 g")
                .kcal(389)
                .protein(17)
                .carbs(66)
                .fat(7)
                .build();
        Pageable pageable = PageRequest.of(0, 20);
        FoodItemResponse response = new FoodItemResponse(foodItem.getId(), "Rolled oats", "100 g", 389, 17, 66, 7);

        when(foodItemRepository.findByNameContainingIgnoreCase("oats", pageable))
                .thenReturn(new PageImpl<>(List.of(foodItem), pageable, 1));
        when(foodItemMapper.toResponse(foodItem)).thenReturn(response);

        PageResponse<FoodItemResponse> result = foodItemService.search("oats", pageable);

        assertThat(result.items()).containsExactly(response);
    }

    @Test
    void search_withBlankQuery_returnsAllFoodItems() {
        Pageable pageable = PageRequest.of(0, 20);
        when(foodItemRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.<FoodItem>of()));

        PageResponse<FoodItemResponse> result = foodItemService.search(null, pageable);

        assertThat(result.items()).isEmpty();
    }
}
