package com.pushprajjaiswal.fittracker.auth.service.impl;

import com.pushprajjaiswal.fittracker.auth.dto.AuthResponse;
import com.pushprajjaiswal.fittracker.auth.dto.LoginRequest;
import com.pushprajjaiswal.fittracker.auth.dto.RefreshTokenRequest;
import com.pushprajjaiswal.fittracker.auth.dto.RegisterRequest;
import com.pushprajjaiswal.fittracker.auth.entity.RefreshToken;
import com.pushprajjaiswal.fittracker.auth.repository.RefreshTokenRepository;
import com.pushprajjaiswal.fittracker.auth.service.AuthService;
import com.pushprajjaiswal.fittracker.common.exception.EmailAlreadyExistsException;
import com.pushprajjaiswal.fittracker.common.exception.InvalidCredentialsException;
import com.pushprajjaiswal.fittracker.common.exception.InvalidRefreshTokenException;
import com.pushprajjaiswal.fittracker.security.jwt.JwtProperties;
import com.pushprajjaiswal.fittracker.security.jwt.JwtService;
import com.pushprajjaiswal.fittracker.user.entity.User;
import com.pushprajjaiswal.fittracker.user.enums.Role;
import com.pushprajjaiswal.fittracker.user.mapper.UserMapper;
import com.pushprajjaiswal.fittracker.user.repository.UserRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Access tokens are stateless JWTs (see {@link JwtService}). Refresh tokens
 * are opaque, rotate on every use, and detect reuse: presenting a token that
 * has already been rotated revokes every active session for that user, on
 * the assumption that a stolen-and-replayed token means the legitimate
 * refresh already happened elsewhere.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final JwtProperties jwtProperties;
    private final RefreshTokenRevocationService refreshTokenRevocationService;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new EmailAlreadyExistsException(request.email());
        }

        User user = User.builder()
                .fullName(request.fullName())
                .email(request.email().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.OWNER)
                .active(true)
                .build();

        user = userRepository.save(user);
        log.info("Registered new user with id {}", user.getId());

        return issueTokens(user);
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email().toLowerCase(), request.password()));
        } catch (BadCredentialsException | DisabledException ex) {
            throw new InvalidCredentialsException();
        }

        User user = userRepository
                .findByEmailIgnoreCase(request.email())
                .orElseThrow(InvalidCredentialsException::new);

        return issueTokens(user);
    }

    @Override
    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String tokenHash = jwtService.hashToken(request.refreshToken());

        RefreshToken storedToken = refreshTokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidRefreshTokenException("Refresh token is invalid."));

        if (storedToken.isRevoked()) {
            log.warn(
                    "Reuse of a revoked refresh token detected for user {}. Revoking all sessions.",
                    storedToken.getUser().getId());
            // A separate REQUIRES_NEW transaction, not a call on this repository
            // directly - see RefreshTokenRevocationService for why that distinction
            // is what makes this revocation survive the throw below.
            refreshTokenRevocationService.revokeAllSessions(storedToken.getUser().getId());
            throw new InvalidRefreshTokenException(
                    "This refresh token has already been used. All sessions have been revoked for security.");
        }

        if (storedToken.isExpired()) {
            throw new InvalidRefreshTokenException("Refresh token has expired. Please log in again.");
        }

        storedToken.setRevoked(true);
        storedToken.setRevokedAt(Instant.now());
        refreshTokenRepository.save(storedToken);

        return issueTokens(storedToken.getUser());
    }

    @Override
    @Transactional
    public void logout(RefreshTokenRequest request) {
        String tokenHash = jwtService.hashToken(request.refreshToken());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            token.setRevoked(true);
            token.setRevokedAt(Instant.now());
            refreshTokenRepository.save(token);
        });
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = jwtService.generateRawRefreshToken();

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(jwtService.hashToken(rawRefreshToken))
                .expiresAt(Instant.now().plusMillis(jwtProperties.refreshTokenExpirationMs()))
                .revoked(false)
                .build();

        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                jwtProperties.accessTokenExpirationMs() / 1000,
                userMapper.toResponse(user));
    }
}
