package com.pushprajjaiswal.fittracker.hydration.repository;

import java.time.LocalDate;

/** One day's summed intake, grouped in the database. */
public interface DailyWaterTotal {

    LocalDate getLoggedOn();

    long getTotalMl();

    long getEntryCount();
}
