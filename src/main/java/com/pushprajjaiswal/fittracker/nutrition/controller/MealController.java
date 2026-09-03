package com.pushprajjaiswal.fittracker.nutrition.controller;

import com.pushprajjaiswal.fittracker.common.response.ApiResponse;
import com.pushprajjaiswal.fittracker.nutrition.dto.AddMealItemRequest;
import com.pushprajjaiswal.fittracker.nutrition.dto.CopyMealsRequest;
import com.pushprajjaiswal.fittracker.nutrition.dto.MealResponse;
import com.pushprajjaiswal.fittracker.nutrition.service.MealService;
import com.pushprajjaiswal.fittracker.security.JwtUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Meals")
@SecurityRequirement(name = "bearerAuth")
public class MealController {

    private final MealService mealService;

    @GetMapping("/meals")
    public ResponseEntity<ApiResponse<List<MealResponse>>> getMealsForDate(
            @AuthenticationPrincipal JwtUserPrincipal principal, @RequestParam LocalDate date) {
        return ResponseEntity.ok(ApiResponse.success(mealService.getMealsForDate(principal.userId(), date)));
    }

    @PostMapping("/meals/{mealId}/items")
    public ResponseEntity<ApiResponse<MealResponse>> addItem(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @PathVariable UUID mealId,
            @Valid @RequestBody AddMealItemRequest request) {
        MealResponse response = mealService.addItem(principal.userId(), mealId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @DeleteMapping("/meal-items/{mealItemId}")
    public ResponseEntity<Void> removeItem(
            @AuthenticationPrincipal JwtUserPrincipal principal, @PathVariable UUID mealItemId) {
        mealService.removeItem(principal.userId(), mealItemId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/meals/copy")
    public ResponseEntity<ApiResponse<List<MealResponse>>> copyMeals(
            @AuthenticationPrincipal JwtUserPrincipal principal, @Valid @RequestBody CopyMealsRequest request) {
        List<MealResponse> response = mealService.copyMeals(principal.userId(), request);
        return ResponseEntity.ok(ApiResponse.success(response, "Meals copied successfully."));
    }
}
