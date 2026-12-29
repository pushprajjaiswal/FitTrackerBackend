package com.pushprajjaiswal.fittracker.exercise.controller;

import com.pushprajjaiswal.fittracker.common.response.ApiResponse;
import com.pushprajjaiswal.fittracker.common.response.PageResponse;
import com.pushprajjaiswal.fittracker.exercise.dto.CreateExerciseRequest;
import com.pushprajjaiswal.fittracker.exercise.dto.ExerciseResponse;
import com.pushprajjaiswal.fittracker.exercise.dto.LastSessionResponse;
import com.pushprajjaiswal.fittracker.exercise.enums.MuscleGroup;
import com.pushprajjaiswal.fittracker.exercise.service.ExerciseService;
import com.pushprajjaiswal.fittracker.security.JwtUserPrincipal;
import com.pushprajjaiswal.fittracker.workout.service.WorkoutSessionService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Depends on {@code WorkoutSessionService} only for the read-only
 * "last-session" lookup. The dependency runs one way - workout already
 * depends on the exercise catalog via foreign keys, so having exercise's
 * *controller* (not its entity or repository) reach into workout at the API
 * layer keeps the module graph a DAG instead of a cycle.
 */
@RestController
@RequestMapping("/api/v1/exercises")
@RequiredArgsConstructor
@Tag(name = "Exercises")
@SecurityRequirement(name = "bearerAuth")
public class ExerciseController {

    private final ExerciseService exerciseService;
    private final WorkoutSessionService workoutSessionService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ExerciseResponse>>> search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) MuscleGroup muscleGroup,
            @RequestParam(required = false) String equipment,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(
                ApiResponse.success(exerciseService.search(query, muscleGroup, equipment, pageable)));
    }

    @GetMapping("/{exerciseId}")
    public ResponseEntity<ApiResponse<ExerciseResponse>> getById(@PathVariable UUID exerciseId) {
        return ResponseEntity.ok(ApiResponse.success(exerciseService.getById(exerciseId)));
    }

    /**
     * The exercise catalog is global and shared, not owned by whoever calls
     * this - so unlike every other write in the API, "authenticated" is not
     * enough. This is the first {@code @PreAuthorize} in the codebase; see
     * {@code SecurityConfig}'s class comment for why {@code @EnableMethodSecurity}
     * was switched on ahead of having anything to enforce with it. It reads
     * against the JWT's {@code role} claim only, no database lookup, the same
     * as every other authorization decision in this API.
     */
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @PostMapping
    public ResponseEntity<ApiResponse<ExerciseResponse>> create(
            @Valid @RequestBody CreateExerciseRequest request) {
        ExerciseResponse response = exerciseService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Exercise created successfully."));
    }

    @GetMapping("/{exerciseId}/last-session")
    public ResponseEntity<ApiResponse<LastSessionResponse>> getLastSession(
            @AuthenticationPrincipal JwtUserPrincipal principal, @PathVariable UUID exerciseId) {
        LastSessionResponse response = workoutSessionService.getLastSession(principal.userId(), exerciseId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
