package com.pushprajjaiswal.fittracker.hydration.dto;

import java.time.LocalDate;

/** One bar on the hydration history chart. */
public record WaterHistoryEntry(LocalDate date, long totalMl, long entryCount, boolean goalReached) {
}
