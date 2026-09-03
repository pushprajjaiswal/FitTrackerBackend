package com.pushprajjaiswal.fittracker.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pushprajjaiswal.fittracker.security.JwtUserPrincipal;
import com.pushprajjaiswal.fittracker.user.entity.User;
import com.pushprajjaiswal.fittracker.user.enums.Role;
import io.jsonwebtoken.JwtException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String TEST_SECRET =
            "test-secret-key-must-be-at-least-256-bits-long-for-hmac-sha256-signing";

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties jwtProperties = new JwtProperties(TEST_SECRET, 900_000L, 2_592_000_000L);
        jwtService = new JwtService(jwtProperties);
    }

    @Test
    void generateAccessToken_thenParseAccessToken_roundTripsAllClaims() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("owner@example.com")
                .role(Role.OWNER)
                .build();

        String token = jwtService.generateAccessToken(user);
        JwtUserPrincipal principal = jwtService.parseAccessToken(token);

        assertThat(principal.userId()).isEqualTo(user.getId());
        assertThat(principal.email()).isEqualTo(user.getEmail());
        assertThat(principal.role()).isEqualTo(Role.OWNER);
    }

    @Test
    void parseAccessToken_withTamperedSignature_throwsJwtException() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("owner@example.com")
                .role(Role.OWNER)
                .build();
        String token = jwtService.generateAccessToken(user);
        String tampered = token.substring(0, token.length() - 4) + "abcd";

        assertThatThrownBy(() -> jwtService.parseAccessToken(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void hashToken_isDeterministicAndDistinguishesDifferentInputs() {
        String rawToken = jwtService.generateRawRefreshToken();

        String hash1 = jwtService.hashToken(rawToken);
        String hash2 = jwtService.hashToken(rawToken);
        String otherHash = jwtService.hashToken(jwtService.generateRawRefreshToken());

        assertThat(hash1).isEqualTo(hash2);
        assertThat(hash1).isNotEqualTo(otherHash);
    }

    @Test
    void generateRawRefreshToken_generatesUniqueValues() {
        String token1 = jwtService.generateRawRefreshToken();
        String token2 = jwtService.generateRawRefreshToken();

        assertThat(token1).isNotEqualTo(token2);
    }
}
