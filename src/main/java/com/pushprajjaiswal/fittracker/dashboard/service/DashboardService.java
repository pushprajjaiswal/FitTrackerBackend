package com.pushprajjaiswal.fittracker.dashboard.service;

import com.pushprajjaiswal.fittracker.dashboard.dto.DashboardResponse;
import java.time.LocalDate;
import java.util.UUID;

public interface DashboardService {

    /** @param date the day to summarise; defaults to today when null */
    DashboardResponse getDashboard(UUID userId, LocalDate date);
}
