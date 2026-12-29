package com.pushprajjaiswal.fittracker.progress.controller;

import com.pushprajjaiswal.fittracker.common.response.ApiResponse;
import com.pushprajjaiswal.fittracker.progress.dto.LogWeightRequest;
import com.pushprajjaiswal.fittracker.progress.dto.WeightLogResponse;
import com.pushprajjaiswal.fittracker.progress.dto.WeightTrendResponse;
import com.pushprajjaiswal.fittracker.progress.service.WeightLogService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/weight-logs")
@RequiredArgsConstructor
@Tag(name = "Progress")
@SecurityRequirement(name = "bearerAuth")
public class WeightLogController {

    private final WeightLogService weightLogService;

    /**
     * Records the day's weight. Returns 200 rather than 201 because logging
     * the same day twice corrects the existing entry instead of creating a
     * second one - the response is the current state of that day either way.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<WeightLogResponse>> logWeight(
            @AuthenticationPrincipal JwtUserPrincipal principal, @Valid @RequestBody LogWeightRequest request) {
        WeightLogResponse response = weightLogService.logWeight(principal.userId(), request);
        return ResponseEntity.ok(ApiResponse.success(response, "Weight logged."));
    }

    /** Readings oldest-first, ready to plot. Defaults to the last 90 days. */
    @GetMapping
    public ResponseEntity<ApiResponse<List<WeightLogResponse>>> getRange(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(weightLogService.getRange(principal.userId(), from, to)));
    }

    @GetMapping("/trend")
    public ResponseEntity<ApiResponse<WeightTrendResponse>> getTrend(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(weightLogService.getTrend(principal.userId(), from, to)));
    }

    @DeleteMapping("/{weightLogId}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal JwtUserPrincipal principal, @PathVariable UUID weightLogId) {
        weightLogService.delete(principal.userId(), weightLogId);
        return ResponseEntity.noContent().build();
    }
}
