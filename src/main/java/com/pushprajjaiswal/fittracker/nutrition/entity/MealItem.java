package com.pushprajjaiswal.fittracker.nutrition.entity;

import com.pushprajjaiswal.fittracker.common.audit.Auditable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * {@code name}/{@code serving}/{@code kcal}/{@code protein}/{@code carbs}/
 * {@code fat} are a snapshot of the {@link FoodItem} at the moment it was
 * logged, not a live join. {@code foodItem} is kept only for traceability -
 * display and totals always read the snapshot columns, so editing the
 * catalog later can never rewrite someone's already-logged food history.
 */
@Entity
@Table(name = "meal_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, of = "id")
public class MealItem extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meal_id", nullable = false)
    private Meal meal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "food_item_id", nullable = false)
    private FoodItem foodItem;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "serving", nullable = false)
    private String serving;

    @Column(name = "kcal", nullable = false)
    private int kcal;

    @Column(name = "protein", nullable = false)
    private int protein;

    @Column(name = "carbs", nullable = false)
    private int carbs;

    @Column(name = "fat", nullable = false)
    private int fat;
}
