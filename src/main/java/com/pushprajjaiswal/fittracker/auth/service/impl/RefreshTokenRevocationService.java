package com.pushprajjaiswal.fittracker.auth.service.impl;

import com.pushprajjaiswal.fittracker.auth.repository.RefreshTokenRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Revokes every refresh token for a user in its own transaction, committed
 * independently of whatever the caller does next.
 *
 * <p>{@code AuthServiceImpl.refresh()} calls this on detecting a reused
 * refresh token, then throws {@code InvalidRefreshTokenException} to fail
 * the request. If that revocation ran inside the same {@code @Transactional}
 * method as the throw, Spring would mark the transaction rollback-only and
 * undo the revocation along with everything else - theft detection would
 * log a warning and silently revoke nothing. {@code REQUIRES_NEW} is what
 * makes it stick: this is a separate Spring-managed bean, so the call goes
 * through its own proxy and opens a genuinely independent transaction that
 * commits before control returns to the caller.
 *
 * <p>Calling {@code @Transactional(propagation = REQUIRES_NEW)} on a method
 * in the *same* class as the caller would not work - Spring's proxy-based
 * AOP only intercepts calls that arrive through the bean's proxy, and a
 * same-class call (essentially {@code this.method(...)}) bypasses it
 * entirely. That is why this lives in its own bean rather than as a private
 * method on {@code AuthServiceImpl}.
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenRevocationService {

    private final RefreshTokenRepository refreshTokenRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeAllSessions(UUID userId) {
        refreshTokenRepository.revokeAllByUserId(userId);
    }
}
