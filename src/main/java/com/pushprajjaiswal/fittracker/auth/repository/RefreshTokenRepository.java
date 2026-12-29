package com.pushprajjaiswal.fittracker.auth.repository;

import com.pushprajjaiswal.fittracker.auth.entity.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("UPDATE RefreshToken rt SET rt.revoked = true, rt.revokedAt = CURRENT_TIMESTAMP "
            + "WHERE rt.user.id = :userId AND rt.revoked = false")
    void revokeAllByUserId(UUID userId);

    /**
     * A row is dead weight once it can never again be presented successfully:
     * either it has naturally expired, or it was revoked - by rotation or by
     * theft detection - long enough ago that there is no remaining reason to
     * keep it for audit purposes. {@code ix_refresh_tokens_expires_at} (V2)
     * exists specifically to make the first half of this query's WHERE
     * clause cheap.
     */
    @Modifying
    @Query("DELETE FROM RefreshToken rt WHERE rt.expiresAt < :now "
            + "OR (rt.revoked = true AND rt.revokedAt < :revokedBefore)")
    int deleteExpiredOrLongRevoked(@Param("now") Instant now, @Param("revokedBefore") Instant revokedBefore);
}
