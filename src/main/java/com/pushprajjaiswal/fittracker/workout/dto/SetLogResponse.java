package com.pushprajjaiswal.fittracker.workout.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record SetLogResponse(UUID id, UUID exerciseId, int setIndex, BigDecimal weight, int reps, boolean completed) {
}
