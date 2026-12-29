package com.pushprajjaiswal.fittracker.nutrition.repository;

import com.pushprajjaiswal.fittracker.nutrition.entity.Meal;
import com.pushprajjaiswal.fittracker.nutrition.enums.MealType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MealRepository extends JpaRepository<Meal, UUID> {

    Optional<Meal> findByUserIdAndDateAndMealType(UUID userId, LocalDate date, MealType mealType);

    @Query("SELECT m FROM Meal m LEFT JOIN FETCH m.items WHERE m.userId = :userId AND m.date = :date")
    List<Meal> findByUserIdAndDateWithItems(UUID userId, LocalDate date);

    @Query("SELECT m FROM Meal m LEFT JOIN FETCH m.items WHERE m.id = :id")
    Optional<Meal> findByIdWithItems(UUID id);

    /**
     * One row of totals for the day, aggregated in SQL. An aggregate query
     * with no GROUP BY always returns exactly one row, so the zeros from
     * COALESCE are what an empty day reports - never an empty result.
     */
    @Query("SELECT COALESCE(SUM(mi.kcal), 0) AS kcal, "
            + "COALESCE(SUM(mi.protein), 0) AS protein, "
            + "COALESCE(SUM(mi.carbs), 0) AS carbs, "
            + "COALESCE(SUM(mi.fat), 0) AS fat, "
            + "COUNT(mi) AS itemCount "
            + "FROM MealItem mi "
            + "WHERE mi.meal.userId = :userId AND mi.meal.date = :date")
    DailyNutritionTotals sumMacrosForDate(@Param("userId") UUID userId, @Param("date") LocalDate date);
}
