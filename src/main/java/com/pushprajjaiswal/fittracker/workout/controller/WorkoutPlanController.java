package com.pushprajjaiswal.fittracker.workout.controller;

import com.pushprajjaiswal.fittracker.common.response.ApiResponse;
import com.pushprajjaiswal.fittracker.security.JwtUserPrincipal;
import com.pushprajjaiswal.fittracker.workout.dto.ReplaceWorkoutPlanRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanResponse;
import com.pushprajjaiswal.fittracker.workout.service.WorkoutPlanService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workout-plans")
@RequiredArgsConstructor
@Tag(name = "Workout Plans")
@SecurityRequirement(name = "bearerAuth")
public class WorkoutPlanController {

    private final WorkoutPlanService workoutPlanService;

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<WorkoutPlanResponse>> getActive(
            @AuthenticationPrincipal JwtUserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(workoutPlanService.getActivePlan(principal.userId())));
    }

    @PutMapping("/active")
    public ResponseEntity<ApiResponse<WorkoutPlanResponse>> replaceActive(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @Valid @RequestBody ReplaceWorkoutPlanRequest request) {
        WorkoutPlanResponse response = workoutPlanService.replaceActivePlan(principal.userId(), request);
        return ResponseEntity.ok(ApiResponse.success(response, "Workout plan saved."));
    }
}
