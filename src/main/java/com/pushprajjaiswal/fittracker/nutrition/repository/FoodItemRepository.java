package com.pushprajjaiswal.fittracker.nutrition.repository;

import com.pushprajjaiswal.fittracker.nutrition.entity.FoodItem;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FoodItemRepository extends JpaRepository<FoodItem, UUID> {

    Page<FoodItem> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
