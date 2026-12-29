package com.pushprajjaiswal.fittracker.nutrition.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.nutrition.dto.AddMealItemRequest;
import com.pushprajjaiswal.fittracker.nutrition.dto.CopyMealsRequest;
import com.pushprajjaiswal.fittracker.nutrition.dto.MealResponse;
import com.pushprajjaiswal.fittracker.nutrition.entity.FoodItem;
import com.pushprajjaiswal.fittracker.nutrition.entity.Meal;
import com.pushprajjaiswal.fittracker.nutrition.entity.MealItem;
import com.pushprajjaiswal.fittracker.nutrition.enums.MealType;
import com.pushprajjaiswal.fittracker.nutrition.mapper.MealMapper;
import com.pushprajjaiswal.fittracker.nutrition.mapper.MealMapperImpl;
import com.pushprajjaiswal.fittracker.nutrition.repository.FoodItemRepository;
import com.pushprajjaiswal.fittracker.nutrition.repository.MealItemRepository;
import com.pushprajjaiswal.fittracker.nutrition.repository.MealRepository;
import com.pushprajjaiswal.fittracker.nutrition.service.impl.MealServiceImpl;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MealServiceImplTest {

    @Mock
    private MealRepository mealRepository;

    @Mock
    private MealItemRepository mealItemRepository;

    @Mock
    private FoodItemRepository foodItemRepository;

    private final MealMapper mealMapper = new MealMapperImpl();

    private MealServiceImpl mealService;

    private final UUID userId = UUID.randomUUID();
    private final LocalDate date = LocalDate.of(2026, 8, 5);

    @BeforeEach
    void setUp() {
        mealService = new MealServiceImpl(mealRepository, mealItemRepository, foodItemRepository, mealMapper);
    }

    @Test
    void getMealsForDate_createsMissingMealsAndReusesExisting() {
        Meal existingBreakfast = Meal.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .date(date)
                .mealType(MealType.BREAKFAST)
                .build();

        when(mealRepository.findByUserIdAndDateAndMealType(userId, date, MealType.BREAKFAST))
                .thenReturn(Optional.of(existingBreakfast));
        when(mealRepository.findByUserIdAndDateAndMealType(userId, date, MealType.LUNCH))
                .thenReturn(Optional.empty());
        when(mealRepository.findByUserIdAndDateAndMealType(userId, date, MealType.DINNER))
                .thenReturn(Optional.empty());
        when(mealRepository.findByUserIdAndDateAndMealType(userId, date, MealType.SNACKS))
                .thenReturn(Optional.empty());
        when(mealRepository.save(any(Meal.class))).thenAnswer(invocation -> {
            Meal meal = invocation.getArgument(0);
            meal.setId(UUID.randomUUID());
            return meal;
        });

        List<MealResponse> responses = mealService.getMealsForDate(userId, date);

        assertThat(responses).hasSize(4);
        assertThat(responses)
                .extracting(MealResponse::mealType)
                .containsExactlyInAnyOrder(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER, MealType.SNACKS);
        // Only the 3 missing meals should be persisted; breakfast already existed.
        verify(mealRepository, times(3)).save(any(Meal.class));
    }

    @Test
    void addItem_snapshotsFoodItemNutritionOntoMealItem() {
        UUID mealId = UUID.randomUUID();
        Meal meal = Meal.builder().id(mealId).userId(userId).date(date).mealType(MealType.BREAKFAST).build();
        FoodItem foodItem = FoodItem.builder()
                .id(UUID.randomUUID())
                .name("Rolled oats")
                .serving("100 g")
                .kcal(389)
                .protein(17)
                .carbs(66)
                .fat(7)
                .build();

        when(mealRepository.findByIdWithItems(mealId)).thenReturn(Optional.of(meal));
        when(foodItemRepository.findById(foodItem.getId())).thenReturn(Optional.of(foodItem));
        when(mealRepository.save(any(Meal.class))).thenReturn(meal);

        MealResponse response = mealService.addItem(userId, mealId, new AddMealItemRequest(foodItem.getId()));

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).name()).isEqualTo("Rolled oats");
        assertThat(response.items().get(0).kcal()).isEqualTo(389);
    }

    @Test
    void addItem_forMealOwnedByAnotherUser_throwsResourceNotFoundException() {
        UUID mealId = UUID.randomUUID();
        Meal meal = Meal.builder()
                .id(mealId)
                .userId(UUID.randomUUID())
                .date(date)
                .mealType(MealType.BREAKFAST)
                .build();

        when(mealRepository.findByIdWithItems(mealId)).thenReturn(Optional.of(meal));

        assertThatThrownBy(
                        () -> mealService.addItem(userId, mealId, new AddMealItemRequest(UUID.randomUUID())))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(foodItemRepository, never()).findById(any());
    }

    @Test
    void removeItem_forItemOwnedByAnotherUser_throwsResourceNotFoundException() {
        UUID mealItemId = UUID.randomUUID();
        Meal otherUsersMeal = Meal.builder()
                .id(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .date(date)
                .mealType(MealType.BREAKFAST)
                .build();
        MealItem mealItem = MealItem.builder().id(mealItemId).meal(otherUsersMeal).build();

        when(mealItemRepository.findByIdWithMeal(mealItemId)).thenReturn(Optional.of(mealItem));

        assertThatThrownBy(() -> mealService.removeItem(userId, mealItemId))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(mealItemRepository, never()).delete(any());
    }

    @Test
    void copyMeals_skipsEmptyMealsAndCopiesItemsIntoTargetDate() {
        LocalDate fromDate = date;
        LocalDate toDate = date.plusDays(1);

        FoodItem foodItem = FoodItem.builder()
                .id(UUID.randomUUID())
                .name("Banana")
                .serving("1 medium")
                .kcal(105)
                .protein(1)
                .carbs(27)
                .fat(0)
                .build();
        MealItem sourceItem = MealItem.builder()
                .id(UUID.randomUUID())
                .name("Banana")
                .serving("1 medium")
                .kcal(105)
                .protein(1)
                .carbs(27)
                .fat(0)
                .foodItem(foodItem)
                .build();

        Meal sourceBreakfast = Meal.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .date(fromDate)
                .mealType(MealType.BREAKFAST)
                .build();
        sourceBreakfast.getItems().add(sourceItem);

        Meal sourceLunch = Meal.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .date(fromDate)
                .mealType(MealType.LUNCH)
                .build(); // empty - should be skipped

        when(mealRepository.findByUserIdAndDateWithItems(userId, fromDate))
                .thenReturn(List.of(sourceBreakfast, sourceLunch));

        Meal targetBreakfast = Meal.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .date(toDate)
                .mealType(MealType.BREAKFAST)
                .build();
        when(mealRepository.findByUserIdAndDateAndMealType(userId, toDate, MealType.BREAKFAST))
                .thenReturn(Optional.of(targetBreakfast));
        when(mealRepository.save(any(Meal.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // getMealsForDate(toDate) at the end needs all 4 slots resolvable.
        when(mealRepository.findByUserIdAndDateAndMealType(userId, toDate, MealType.LUNCH))
                .thenReturn(Optional.of(Meal.builder()
                        .id(UUID.randomUUID())
                        .userId(userId)
                        .date(toDate)
                        .mealType(MealType.LUNCH)
                        .build()));
        when(mealRepository.findByUserIdAndDateAndMealType(userId, toDate, MealType.DINNER))
                .thenReturn(Optional.of(Meal.builder()
                        .id(UUID.randomUUID())
                        .userId(userId)
                        .date(toDate)
                        .mealType(MealType.DINNER)
                        .build()));
        when(mealRepository.findByUserIdAndDateAndMealType(userId, toDate, MealType.SNACKS))
                .thenReturn(Optional.of(Meal.builder()
                        .id(UUID.randomUUID())
                        .userId(userId)
                        .date(toDate)
                        .mealType(MealType.SNACKS)
                        .build()));

        List<MealResponse> result = mealService.copyMeals(userId, new CopyMealsRequest(fromDate, toDate));

        MealResponse copiedBreakfast = result.stream()
                .filter(meal -> meal.mealType() == MealType.BREAKFAST)
                .findFirst()
                .orElseThrow();
        assertThat(copiedBreakfast.items()).hasSize(1);
        assertThat(copiedBreakfast.items().get(0).name()).isEqualTo("Banana");

        MealResponse copiedLunch = result.stream()
                .filter(meal -> meal.mealType() == MealType.LUNCH)
                .findFirst()
                .orElseThrow();
        assertThat(copiedLunch.items()).isEmpty();
    }

    @Test
    void copyMeals_forATargetMealThatAlreadyHasItems_doesNotAddADuplicate() {
        LocalDate fromDate = date;
        LocalDate toDate = date.plusDays(1);

        FoodItem foodItem = FoodItem.builder()
                .id(UUID.randomUUID())
                .name("Banana")
                .serving("1 medium")
                .kcal(105)
                .protein(1)
                .carbs(27)
                .fat(0)
                .build();
        MealItem sourceItem = MealItem.builder()
                .id(UUID.randomUUID())
                .name("Banana")
                .serving("1 medium")
                .kcal(105)
                .protein(1)
                .carbs(27)
                .fat(0)
                .foodItem(foodItem)
                .build();

        Meal sourceBreakfast = Meal.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .date(fromDate)
                .mealType(MealType.BREAKFAST)
                .build();
        sourceBreakfast.getItems().add(sourceItem);

        when(mealRepository.findByUserIdAndDateWithItems(userId, fromDate)).thenReturn(List.of(sourceBreakfast));

        // The target day was already populated - by an earlier copy, or by
        // the user themselves - with a different item.
        MealItem alreadyThere = MealItem.builder()
                .id(UUID.randomUUID())
                .name("Oats")
                .serving("100 g")
                .kcal(389)
                .protein(17)
                .carbs(66)
                .fat(7)
                .build();
        Meal targetBreakfast = Meal.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .date(toDate)
                .mealType(MealType.BREAKFAST)
                .build();
        targetBreakfast.getItems().add(alreadyThere);

        when(mealRepository.findByUserIdAndDateAndMealType(userId, toDate, MealType.BREAKFAST))
                .thenReturn(Optional.of(targetBreakfast));
        when(mealRepository.findByUserIdAndDateAndMealType(userId, toDate, MealType.LUNCH))
                .thenReturn(Optional.of(Meal.builder()
                        .id(UUID.randomUUID())
                        .userId(userId)
                        .date(toDate)
                        .mealType(MealType.LUNCH)
                        .build()));
        when(mealRepository.findByUserIdAndDateAndMealType(userId, toDate, MealType.DINNER))
                .thenReturn(Optional.of(Meal.builder()
                        .id(UUID.randomUUID())
                        .userId(userId)
                        .date(toDate)
                        .mealType(MealType.DINNER)
                        .build()));
        when(mealRepository.findByUserIdAndDateAndMealType(userId, toDate, MealType.SNACKS))
                .thenReturn(Optional.of(Meal.builder()
                        .id(UUID.randomUUID())
                        .userId(userId)
                        .date(toDate)
                        .mealType(MealType.SNACKS)
                        .build()));

        List<MealResponse> result = mealService.copyMeals(userId, new CopyMealsRequest(fromDate, toDate));

        MealResponse breakfast = result.stream()
                .filter(meal -> meal.mealType() == MealType.BREAKFAST)
                .findFirst()
                .orElseThrow();
        // Still just the one item that was already there - not two, and not swapped for the source's.
        assertThat(breakfast.items()).hasSize(1);
        assertThat(breakfast.items().get(0).name()).isEqualTo("Oats");
        verify(mealRepository, never()).save(targetBreakfast);
    }
}
