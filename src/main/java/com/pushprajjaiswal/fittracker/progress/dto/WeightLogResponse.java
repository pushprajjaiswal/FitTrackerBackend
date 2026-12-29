package com.pushprajjaiswal.fittracker.progress.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record WeightLogResponse(UUID id, LocalDate loggedOn, BigDecimal weightKg, String note) {
}
