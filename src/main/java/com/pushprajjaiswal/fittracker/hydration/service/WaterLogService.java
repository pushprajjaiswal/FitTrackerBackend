package com.pushprajjaiswal.fittracker.hydration.service;

import com.pushprajjaiswal.fittracker.hydration.dto.AddWaterRequest;
import com.pushprajjaiswal.fittracker.hydration.dto.DailyWaterResponse;
import com.pushprajjaiswal.fittracker.hydration.dto.UpdateWaterGoalRequest;
import com.pushprajjaiswal.fittracker.hydration.dto.WaterHistoryEntry;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface WaterLogService {

    /** Adds one drink and returns the day it landed on, recalculated. */
    DailyWaterResponse addWater(UUID userId, AddWaterRequest request);

    DailyWaterResponse getDay(UUID userId, LocalDate date);

    /** Daily totals across a range. Days with nothing logged are returned as zero. */
    List<WaterHistoryEntry> getHistory(UUID userId, LocalDate from, LocalDate to);

    DailyWaterResponse removeEntry(UUID userId, UUID waterLogId);

    DailyWaterResponse updateGoal(UUID userId, UpdateWaterGoalRequest request);
}
