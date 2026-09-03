package com.pushprajjaiswal.fittracker.workout.controller;

import com.pushprajjaiswal.fittracker.common.response.ApiResponse;
import com.pushprajjaiswal.fittracker.security.JwtUserPrincipal;
import com.pushprajjaiswal.fittracker.workout.dto.StartWorkoutSessionRequest;
import com.pushprajjaiswal.fittracker.workout.dto.UpdateSetLogRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutSessionResponse;
import com.pushprajjaiswal.fittracker.workout.service.WorkoutSessionService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workout-sessions")
@RequiredArgsConstructor
@Tag(name = "Workout Sessions")
@SecurityRequirement(name = "bearerAuth")
public class WorkoutSessionController {

    private final WorkoutSessionService workoutSessionService;

    /**
     * Idempotent by design: if the caller already has an ACTIVE session,
     * this returns it instead of starting a second one (the database also
     * enforces one-active-session-per-user via a partial unique index).
     */
    @PostMapping
    public ResponseEntity<ApiResponse<WorkoutSessionResponse>> start(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @Valid @RequestBody StartWorkoutSessionRequest request) {
        WorkoutSessionResponse response = workoutSessionService.startOrResumeSession(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<WorkoutSessionResponse>> getActive(
            @AuthenticationPrincipal JwtUserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(workoutSessionService.getActiveSession(principal.userId())));
    }

    @GetMapping("/{sessionId}")
    public ResponseEntity<ApiResponse<WorkoutSessionResponse>> getById(
            @AuthenticationPrincipal JwtUserPrincipal principal, @PathVariable UUID sessionId) {
        return ResponseEntity.ok(
                ApiResponse.success(workoutSessionService.getById(principal.userId(), sessionId)));
    }

    @PatchMapping("/{sessionId}/finish")
    public ResponseEntity<ApiResponse<WorkoutSessionResponse>> finish(
            @AuthenticationPrincipal JwtUserPrincipal principal, @PathVariable UUID sessionId) {
        WorkoutSessionResponse response = workoutSessionService.finishSession(principal.userId(), sessionId);
        return ResponseEntity.ok(ApiResponse.success(response, "Workout session completed."));
    }

    @PatchMapping("/{sessionId}/set-logs/{setLogId}")
    public ResponseEntity<ApiResponse<WorkoutSessionResponse>> updateSetLog(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @PathVariable UUID sessionId,
            @PathVariable UUID setLogId,
            @Valid @RequestBody UpdateSetLogRequest request) {
        WorkoutSessionResponse response =
                workoutSessionService.updateSetLog(principal.userId(), sessionId, setLogId, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
