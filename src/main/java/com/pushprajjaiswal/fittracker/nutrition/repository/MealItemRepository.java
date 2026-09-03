package com.pushprajjaiswal.fittracker.nutrition.repository;

import com.pushprajjaiswal.fittracker.nutrition.entity.MealItem;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MealItemRepository extends JpaRepository<MealItem, UUID> {

    @Query("SELECT mi FROM MealItem mi JOIN FETCH mi.meal WHERE mi.id = :id")
    Optional<MealItem> findByIdWithMeal(UUID id);
}
