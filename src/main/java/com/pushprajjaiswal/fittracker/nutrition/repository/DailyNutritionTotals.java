package com.pushprajjaiswal.fittracker.nutrition.repository;

/**
 * Daily macro totals summed by the database. Reads the snapshot columns on
 * {@code meal_items}, never a live join to the food catalog, so historical
 * days keep the numbers they were logged with.
 */
public interface DailyNutritionTotals {

    long getKcal();

    long getProtein();

    long getCarbs();

    long getFat();

    long getItemCount();
}
