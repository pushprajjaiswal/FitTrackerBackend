package com.pushprajjaiswal.fittracker.nutrition.repository;

import com.pushprajjaiswal.fittracker.nutrition.entity.Meal;
import com.pushprajjaiswal.fittracker.nutrition.enums.MealType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MealRepository extends JpaRepository<Meal, UUID> {

    Optional<Meal> findByUserIdAndDateAndMealType(UUID userId, LocalDate date, MealType mealType);

    @Query("SELECT m FROM Meal m LEFT JOIN FETCH m.items WHERE m.userId = :userId AND m.date = :date")
    List<Meal> findByUserIdAndDateWithItems(UUID userId, LocalDate date);

    @Query("SELECT m FROM Meal m LEFT JOIN FETCH m.items WHERE m.id = :id")
    Optional<Meal> findByIdWithItems(UUID id);
}
