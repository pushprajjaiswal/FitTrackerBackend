package com.pushprajjaiswal.fittracker.progress.service;

import com.pushprajjaiswal.fittracker.progress.dto.LogWeightRequest;
import com.pushprajjaiswal.fittracker.progress.dto.WeightLogResponse;
import com.pushprajjaiswal.fittracker.progress.dto.WeightTrendResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface WeightLogService {

    /** Creates the day's reading, or corrects it if one already exists. */
    WeightLogResponse logWeight(UUID userId, LogWeightRequest request);

    /** Readings in the window, oldest first. Null bounds default to the last 90 days. */
    List<WeightLogResponse> getRange(UUID userId, LocalDate from, LocalDate to);

    WeightTrendResponse getTrend(UUID userId, LocalDate from, LocalDate to);

    void delete(UUID userId, UUID weightLogId);
}
