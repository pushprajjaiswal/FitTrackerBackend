package com.pushprajjaiswal.fittracker.hydration.dto;

import java.time.Instant;
import java.util.UUID;

public record WaterLogResponse(UUID id, int amountMl, Instant loggedAt) {
}
