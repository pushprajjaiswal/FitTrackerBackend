package com.pushprajjaiswal.fittracker.nutrition.service.impl;

import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.nutrition.dto.AddMealItemRequest;
import com.pushprajjaiswal.fittracker.nutrition.dto.CopyMealsRequest;
import com.pushprajjaiswal.fittracker.nutrition.dto.MealResponse;
import com.pushprajjaiswal.fittracker.nutrition.entity.FoodItem;
import com.pushprajjaiswal.fittracker.nutrition.entity.Meal;
import com.pushprajjaiswal.fittracker.nutrition.entity.MealItem;
import com.pushprajjaiswal.fittracker.nutrition.enums.MealType;
import com.pushprajjaiswal.fittracker.nutrition.mapper.MealMapper;
import com.pushprajjaiswal.fittracker.nutrition.repository.FoodItemRepository;
import com.pushprajjaiswal.fittracker.nutrition.repository.MealItemRepository;
import com.pushprajjaiswal.fittracker.nutrition.repository.MealRepository;
import com.pushprajjaiswal.fittracker.nutrition.service.MealService;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@code getMealsForDate} lazily creates the day's four meal rows the first
 * time they're requested, rather than requiring a separate "create meal"
 * call - the mobile app always expects Breakfast/Lunch/Dinner/Snacks to
 * exist. This stays correctly idempotent: the (user_id, date, meal_type)
 * unique constraint means repeated calls for the same date never create
 * duplicates, so the observable result never changes after the first call.
 *
 * <p>{@code copyMeals} is idempotent the same way, but by application logic
 * rather than a database constraint: a target meal that already has items
 * is left untouched rather than appended to, so calling copy twice for the
 * same date pair does not double the target day's food.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MealServiceImpl implements MealService {

    private final MealRepository mealRepository;
    private final MealItemRepository mealItemRepository;
    private final FoodItemRepository foodItemRepository;
    private final MealMapper mealMapper;

    @Override
    @Transactional
    public List<MealResponse> getMealsForDate(UUID userId, LocalDate date) {
        return Arrays.stream(MealType.values())
                .map(mealType -> getOrCreateMeal(userId, date, mealType))
                .map(mealMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public MealResponse addItem(UUID userId, UUID mealId, AddMealItemRequest request) {
        Meal meal = mealRepository
                .findByIdWithItems(mealId)
                .filter(candidate -> candidate.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Meal not found."));

        FoodItem foodItem = foodItemRepository
                .findById(request.foodItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Food item not found."));

        meal.getItems().add(snapshotFoodItem(meal, foodItem));

        Meal saved = mealRepository.save(meal);
        log.info("Added food item {} to meal {} for user {}", foodItem.getId(), mealId, userId);

        return mealMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void removeItem(UUID userId, UUID mealItemId) {
        MealItem mealItem = mealItemRepository
                .findByIdWithMeal(mealItemId)
                .filter(candidate -> candidate.getMeal().getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Meal item not found."));

        mealItemRepository.delete(mealItem);
    }

    @Override
    @Transactional
    public List<MealResponse> copyMeals(UUID userId, CopyMealsRequest request) {
        List<Meal> sourceMeals = mealRepository.findByUserIdAndDateWithItems(userId, request.fromDate());

        for (Meal sourceMeal : sourceMeals) {
            if (sourceMeal.getItems().isEmpty()) {
                continue;
            }

            Meal targetMeal = getOrCreateMeal(userId, request.toDate(), sourceMeal.getMealType());
            // Idempotency: a target meal that already has items has either
            // already received this exact copy, or the user has started
            // building that meal themselves. Either way, appending again
            // would duplicate or clobber real data - so a non-empty target
            // is left alone rather than added to.
            if (!targetMeal.getItems().isEmpty()) {
                continue;
            }
            for (MealItem sourceItem : sourceMeal.getItems()) {
                targetMeal.getItems().add(copySnapshot(targetMeal, sourceItem));
            }
            mealRepository.save(targetMeal);
        }

        log.info("Copied meals for user {} from {} to {}", userId, request.fromDate(), request.toDate());

        return getMealsForDate(userId, request.toDate());
    }

    private Meal getOrCreateMeal(UUID userId, LocalDate date, MealType mealType) {
        return mealRepository
                .findByUserIdAndDateAndMealType(userId, date, mealType)
                .orElseGet(() -> mealRepository.save(
                        Meal.builder().userId(userId).date(date).mealType(mealType).build()));
    }

    private MealItem snapshotFoodItem(Meal meal, FoodItem foodItem) {
        return MealItem.builder()
                .meal(meal)
                .foodItem(foodItem)
                .name(foodItem.getName())
                .serving(foodItem.getServing())
                .kcal(foodItem.getKcal())
                .protein(foodItem.getProtein())
                .carbs(foodItem.getCarbs())
                .fat(foodItem.getFat())
                .build();
    }

    private MealItem copySnapshot(Meal targetMeal, MealItem sourceItem) {
        return MealItem.builder()
                .meal(targetMeal)
                .foodItem(sourceItem.getFoodItem())
                .name(sourceItem.getName())
                .serving(sourceItem.getServing())
                .kcal(sourceItem.getKcal())
                .protein(sourceItem.getProtein())
                .carbs(sourceItem.getCarbs())
                .fat(sourceItem.getFat())
                .build();
    }
}
