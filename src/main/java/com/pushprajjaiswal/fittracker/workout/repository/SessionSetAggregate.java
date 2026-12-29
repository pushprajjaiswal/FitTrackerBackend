package com.pushprajjaiswal.fittracker.workout.repository;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Per-session set totals, computed by the database rather than by loading
 * every {@code SetLog} into memory. One grouped query covers a whole page of
 * history, so listing sessions costs two queries regardless of page size.
 */
public interface SessionSetAggregate {

    UUID getSessionId();

    long getTotalSets();

    long getCompletedSets();

    long getExerciseCount();

    BigDecimal getTotalVolume();
}
