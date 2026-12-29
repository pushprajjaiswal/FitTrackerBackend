package com.pushprajjaiswal.fittracker.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.pushprajjaiswal.fittracker.auth.dto.AuthResponse;
import com.pushprajjaiswal.fittracker.auth.dto.RefreshTokenRequest;
import com.pushprajjaiswal.fittracker.auth.dto.RegisterRequest;
import com.pushprajjaiswal.fittracker.auth.repository.RefreshTokenRepository;
import com.pushprajjaiswal.fittracker.common.response.ApiResponse;
import com.pushprajjaiswal.fittracker.support.AbstractIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Exercises the real HTTP stack against a real PostgreSQL - the actual
 * {@code JwtAuthenticationFilter}, the actual {@code SecurityFilterChain},
 * and actual transaction commit/rollback, none of which a mocked repository
 * can stand in for.
 *
 * <p>{@link #refresh_withReplayedRevokedToken_revokesEveryActiveSession()}
 * is the regression test for the transaction-boundary bug found in the
 * original code review: on detecting reuse of an already-rotated refresh
 * token, {@code AuthServiceImpl.refresh()} called
 * {@code refreshTokenRepository.revokeAllByUserId(...)} and then threw
 * {@code InvalidRefreshTokenException} - inside the same
 * {@code @Transactional} method. Spring marks a transaction rollback-only on
 * any unchecked exception, so the throw undid the revocation along with
 * everything else in that transaction; the legitimately-rotated token kept
 * working. The unit test for this path passed throughout, because it only
 * asserts that {@code revokeAllByUserId(...)} was *called* on a mock - a
 * mock has no transaction to roll back, so it could never have caught this.
 * Only a test against a real database, checking the row is actually
 * revoked after the call returns, can prove the fix holds.
 */
class AuthFlowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    private static final ParameterizedTypeReference<ApiResponse<AuthResponse>> AUTH_RESPONSE =
            new ParameterizedTypeReference<>() {};

    private AuthResponse register() {
        RegisterRequest request = new RegisterRequest(
                "Test User", "user-" + UUID.randomUUID() + "@example.com", "password123");
        ResponseEntity<ApiResponse<AuthResponse>> response =
                restTemplate.exchange("/api/v1/auth/register", HttpMethod.POST,
                        new HttpEntity<>(request), AUTH_RESPONSE);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody().data();
    }

    private ResponseEntity<ApiResponse<AuthResponse>> refresh(String refreshToken) {
        return restTemplate.exchange(
                "/api/v1/auth/refresh",
                HttpMethod.POST,
                new HttpEntity<>(new RefreshTokenRequest(refreshToken)),
                AUTH_RESPONSE);
    }

    @Test
    void register_thenCallProtectedEndpoint_succeedsWithTheIssuedAccessToken() {
        AuthResponse tokens = register();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(tokens.accessToken());
        ResponseEntity<String> response = restTemplate.exchange(
                "/api/v1/users/me",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains(tokens.user().email());
    }

    @Test
    void refresh_withValidToken_rotatesToANewPairAndInvalidatesTheOld() {
        AuthResponse initial = register();

        ResponseEntity<ApiResponse<AuthResponse>> rotated = refresh(initial.refreshToken());
        assertThat(rotated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(rotated.getBody().data().refreshToken()).isNotEqualTo(initial.refreshToken());

        // The original token is now rotated-away; presenting it again must fail.
        ResponseEntity<ApiResponse<AuthResponse>> replay = refresh(initial.refreshToken());
        assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void refresh_withReplayedRevokedToken_revokesEveryActiveSession() {
        AuthResponse initial = register();

        // Legitimate rotation: initial.refreshToken() is now revoked, rotated.refreshToken() is live.
        AuthResponse rotated = refresh(initial.refreshToken()).getBody().data();

        // Replaying the already-rotated token simulates a stolen-and-replayed
        // token: the legitimate holder already rotated it once, so a second
        // presentation of the same raw value can only mean someone else has it.
        ResponseEntity<ApiResponse<AuthResponse>> replay = refresh(initial.refreshToken());
        assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(replay.getBody().message()).contains("All sessions have been revoked");

        // The actual regression check: the token that was legitimately issued
        // by the rotation above must now be dead too, because theft detection
        // is supposed to revoke every active session for this user - not just
        // reject the replayed one.
        ResponseEntity<ApiResponse<AuthResponse>> useRotatedToken = refresh(rotated.refreshToken());
        assertThat(useRotatedToken.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        // And confirm it directly against the database, not just via the API
        // response - this is what a mock-based test structurally cannot do.
        UUID userId = rotated.user().id();
        assertThat(refreshTokenRepository.findAll().stream()
                        .filter(token -> token.getUser().getId().equals(userId)))
                .allSatisfy(token -> assertThat(token.isRevoked()).isTrue());
    }
}
