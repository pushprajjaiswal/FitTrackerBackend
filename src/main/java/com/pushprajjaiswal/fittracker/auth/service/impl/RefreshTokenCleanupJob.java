package com.pushprajjaiswal.fittracker.auth.service.impl;

import com.pushprajjaiswal.fittracker.auth.repository.RefreshTokenRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@code refresh_tokens} has no natural upper bound otherwise: every login,
 * refresh, and theft-detection event adds a row and none of them are ever
 * deleted on their own. This runs daily rather than, say, on every refresh
 * call, because reaping dead rows is a housekeeping concern with no user
 * waiting on it - it does not belong on the latency path of a real request.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenCleanupJob {

    /**
     * How long a revoked token is kept past its revocation before it is
     * purged, independent of its full expiry. A token is unusable the
     * instant it is revoked; this window exists only so a revoked row is
     * still there to look at for a little while if something needs
     * investigating, not because the token itself is still good for
     * anything.
     */
    private static final Duration REVOKED_RETENTION = Duration.ofDays(1);

    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void purgeExpiredAndLongRevokedTokens() {
        Instant now = Instant.now(clock);
        int deleted = refreshTokenRepository.deleteExpiredOrLongRevoked(now, now.minus(REVOKED_RETENTION));
        if (deleted > 0) {
            log.info("Purged {} expired or long-revoked refresh tokens", deleted);
        }
    }
}
