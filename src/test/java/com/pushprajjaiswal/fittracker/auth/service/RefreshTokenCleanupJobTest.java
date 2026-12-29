package com.pushprajjaiswal.fittracker.auth.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pushprajjaiswal.fittracker.auth.repository.RefreshTokenRepository;
import com.pushprajjaiswal.fittracker.auth.service.impl.RefreshTokenCleanupJob;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RefreshTokenCleanupJobTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenCleanupJob job;

    private static final Instant NOW = Instant.parse("2026-03-15T03:00:00Z");
    private final Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        job = new RefreshTokenCleanupJob(refreshTokenRepository, fixedClock);
    }

    @Test
    void purgeExpiredAndLongRevokedTokens_passesNowAndTheOneDayRevokedCutoff() {
        when(refreshTokenRepository.deleteExpiredOrLongRevoked(any(), any())).thenReturn(0);

        job.purgeExpiredAndLongRevokedTokens();

        verify(refreshTokenRepository).deleteExpiredOrLongRevoked(eq(NOW), eq(NOW.minus(Duration.ofDays(1))));
    }
}
