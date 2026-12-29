package com.pushprajjaiswal.fittracker.hydration.controller;

import com.pushprajjaiswal.fittracker.common.response.ApiResponse;
import com.pushprajjaiswal.fittracker.hydration.dto.AddWaterRequest;
import com.pushprajjaiswal.fittracker.hydration.dto.DailyWaterResponse;
import com.pushprajjaiswal.fittracker.hydration.dto.UpdateWaterGoalRequest;
import com.pushprajjaiswal.fittracker.hydration.dto.WaterHistoryEntry;
import com.pushprajjaiswal.fittracker.hydration.service.WaterLogService;
import com.pushprajjaiswal.fittracker.security.JwtUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Every mutating endpoint answers with the full recalculated day, so one tap
 * on "+250 ml" is one round trip and the client never has to re-fetch to
 * refresh its progress ring.
 */
@RestController
@RequestMapping("/api/v1/water-logs")
@RequiredArgsConstructor
@Tag(name = "Water")
@SecurityRequirement(name = "bearerAuth")
public class WaterLogController {

    private final WaterLogService waterLogService;

    @PostMapping
    public ResponseEntity<ApiResponse<DailyWaterResponse>> addWater(
            @AuthenticationPrincipal JwtUserPrincipal principal, @Valid @RequestBody AddWaterRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success(waterLogService.addWater(principal.userId(), request), "Water logged."));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<DailyWaterResponse>> getDay(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.success(waterLogService.getDay(principal.userId(), date)));
    }

    /** Daily totals for a chart. Defaults to the last 30 days. */
    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<WaterHistoryEntry>>> getHistory(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(waterLogService.getHistory(principal.userId(), from, to)));
    }

    @DeleteMapping("/{waterLogId}")
    public ResponseEntity<ApiResponse<DailyWaterResponse>> removeEntry(
            @AuthenticationPrincipal JwtUserPrincipal principal, @PathVariable UUID waterLogId) {
        return ResponseEntity.ok(
                ApiResponse.success(waterLogService.removeEntry(principal.userId(), waterLogId), "Entry removed."));
    }

    @PutMapping("/goal")
    public ResponseEntity<ApiResponse<DailyWaterResponse>> updateGoal(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @Valid @RequestBody UpdateWaterGoalRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success(waterLogService.updateGoal(principal.userId(), request), "Daily goal updated."));
    }
}
