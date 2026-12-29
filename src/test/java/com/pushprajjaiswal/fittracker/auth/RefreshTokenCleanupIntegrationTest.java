package com.pushprajjaiswal.fittracker.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.pushprajjaiswal.fittracker.auth.entity.RefreshToken;
import com.pushprajjaiswal.fittracker.auth.repository.RefreshTokenRepository;
import com.pushprajjaiswal.fittracker.support.AbstractIntegrationTest;
import com.pushprajjaiswal.fittracker.user.entity.User;
import com.pushprajjaiswal.fittracker.user.enums.Role;
import com.pushprajjaiswal.fittracker.user.repository.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/**
 * Proves the deletion boundaries in {@code deleteExpiredOrLongRevoked}
 * against real PostgreSQL date comparisons, not a mocked repository. A mock
 * can only prove the method was called with the arguments the service
 * computed; it cannot prove that {@code rt.expiresAt < :now} actually
 * excludes a still-valid token, or that a token revoked five minutes ago
 * survives while one revoked two days ago does not.
 */
class RefreshTokenCleanupIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    private User persistUser() {
        return userRepository.save(User.builder()
                .fullName("Cleanup Test User")
                .email("cleanup-" + UUID.randomUUID() + "@example.com")
                .passwordHash("irrelevant-for-this-test")
                .role(Role.OWNER)
                .active(true)
                .build());
    }

    private RefreshToken persistToken(User user, Instant expiresAt, boolean revoked, Instant revokedAt) {
        return refreshTokenRepository.save(RefreshToken.builder()
                .user(user)
                .tokenHash(UUID.randomUUID().toString())
                .expiresAt(expiresAt)
                .revoked(revoked)
                .revokedAt(revokedAt)
                .build());
    }

    /**
     * {@code deleteExpiredOrLongRevoked} is a custom {@code @Modifying}
     * query - unlike {@code save}/{@code delete} on {@code SimpleJpaRepository},
     * it does not wrap itself in a transaction, and Spring Data throws
     * {@code InvalidDataAccessApiUsageException} if none is active. The real
     * job supplies one via its own {@code @Transactional}; this test needs
     * its own for the same reason.
     */
    @Test
    @Transactional
    void deleteExpiredOrLongRevoked_removesOnlyExpiredOrLongRevokedTokens() {
        User user = persistUser();
        Instant now = Instant.now();
        Instant revokedCutoff = now.minus(Duration.ofDays(1));

        RefreshToken valid = persistToken(user, now.plus(Duration.ofDays(30)), false, null);
        RefreshToken expired = persistToken(user, now.minus(Duration.ofMinutes(1)), false, null);
        RefreshToken revokedRecently =
                persistToken(user, now.plus(Duration.ofDays(30)), true, now.minus(Duration.ofHours(1)));
        RefreshToken revokedLongAgo =
                persistToken(user, now.plus(Duration.ofDays(30)), true, now.minus(Duration.ofDays(2)));

        int deleted = refreshTokenRepository.deleteExpiredOrLongRevoked(now, revokedCutoff);

        assertThat(deleted).isEqualTo(2);

        List<UUID> remainingIds =
                refreshTokenRepository.findAll().stream().map(RefreshToken::getId).toList();
        assertThat(remainingIds).containsExactlyInAnyOrder(valid.getId(), revokedRecently.getId());
        assertThat(remainingIds).doesNotContain(expired.getId(), revokedLongAgo.getId());
    }
}
