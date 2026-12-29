package com.pushprajjaiswal.fittracker.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pushprajjaiswal.fittracker.auth.dto.AuthResponse;
import com.pushprajjaiswal.fittracker.auth.dto.LoginRequest;
import com.pushprajjaiswal.fittracker.auth.dto.RefreshTokenRequest;
import com.pushprajjaiswal.fittracker.auth.dto.RegisterRequest;
import com.pushprajjaiswal.fittracker.auth.entity.RefreshToken;
import com.pushprajjaiswal.fittracker.auth.repository.RefreshTokenRepository;
import com.pushprajjaiswal.fittracker.auth.service.impl.AuthServiceImpl;
import com.pushprajjaiswal.fittracker.auth.service.impl.RefreshTokenRevocationService;
import com.pushprajjaiswal.fittracker.common.exception.EmailAlreadyExistsException;
import com.pushprajjaiswal.fittracker.common.exception.InvalidCredentialsException;
import com.pushprajjaiswal.fittracker.common.exception.InvalidRefreshTokenException;
import com.pushprajjaiswal.fittracker.security.jwt.JwtProperties;
import com.pushprajjaiswal.fittracker.security.jwt.JwtService;
import com.pushprajjaiswal.fittracker.user.dto.UserResponse;
import com.pushprajjaiswal.fittracker.user.entity.User;
import com.pushprajjaiswal.fittracker.user.enums.Role;
import com.pushprajjaiswal.fittracker.user.mapper.UserMapper;
import com.pushprajjaiswal.fittracker.user.repository.UserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserMapper userMapper;

    @Mock
    private RefreshTokenRevocationService refreshTokenRevocationService;

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        JwtProperties jwtProperties = new JwtProperties("test-secret", 900_000L, 2_592_000_000L);
        authService = new AuthServiceImpl(
                userRepository,
                refreshTokenRepository,
                passwordEncoder,
                authenticationManager,
                jwtService,
                userMapper,
                jwtProperties,
                refreshTokenRevocationService);
    }

    @Test
    void register_withNewEmail_createsUserAndReturnsTokens() {
        RegisterRequest request = new RegisterRequest("Ada Lovelace", "ada@example.com", "password123");
        when(userRepository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(UUID.randomUUID());
            return user;
        });
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("access-token");
        when(jwtService.generateRawRefreshToken()).thenReturn("raw-refresh-token");
        when(jwtService.hashToken("raw-refresh-token")).thenReturn("hashed-refresh-token");
        when(userMapper.toResponse(any(User.class)))
                .thenReturn(new UserResponse(
                        UUID.randomUUID(), "ada@example.com", "Ada Lovelace", Role.OWNER, Instant.now()));

        AuthResponse response = authService.register(request);

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("raw-refresh-token");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getRole()).isEqualTo(Role.OWNER);
        assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("hashed-password");

        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void register_withExistingEmail_throwsEmailAlreadyExistsException() {
        RegisterRequest request = new RegisterRequest("Ada Lovelace", "ada@example.com", "password123");
        when(userRepository.existsByEmailIgnoreCase("ada@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request)).isInstanceOf(EmailAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void login_withBadCredentials_throwsInvalidCredentialsException() {
        LoginRequest request = new LoginRequest("ada@example.com", "wrong-password");
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad creds"));

        assertThatThrownBy(() -> authService.login(request)).isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_withValidCredentials_returnsTokens() {
        LoginRequest request = new LoginRequest("ada@example.com", "password123");
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("ada@example.com")
                .role(Role.OWNER)
                .build();

        when(userRepository.findByEmailIgnoreCase("ada@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user)).thenReturn("access-token");
        when(jwtService.generateRawRefreshToken()).thenReturn("raw-refresh-token");
        when(jwtService.hashToken("raw-refresh-token")).thenReturn("hashed-refresh-token");
        when(userMapper.toResponse(user))
                .thenReturn(new UserResponse(user.getId(), user.getEmail(), "Ada Lovelace", Role.OWNER, Instant.now()));

        AuthResponse response = authService.login(request);

        assertThat(response.accessToken()).isEqualTo("access-token");
        verify(authenticationManager).authenticate(any());
    }

    @Test
    void refresh_withRevokedToken_revokesAllSessionsAndThrows() {
        RefreshTokenRequest request = new RefreshTokenRequest("stolen-token");
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("ada@example.com")
                .role(Role.OWNER)
                .build();
        RefreshToken revokedToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .tokenHash("hashed-token")
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(true)
                .build();

        when(jwtService.hashToken("stolen-token")).thenReturn("hashed-token");
        when(refreshTokenRepository.findByTokenHash("hashed-token")).thenReturn(Optional.of(revokedToken));

        assertThatThrownBy(() -> authService.refresh(request)).isInstanceOf(InvalidRefreshTokenException.class);

        verify(refreshTokenRevocationService).revokeAllSessions(user.getId());
        verify(refreshTokenRepository, never()).revokeAllByUserId(any());
    }

    @Test
    void refresh_withExpiredToken_throwsInvalidRefreshTokenException() {
        RefreshTokenRequest request = new RefreshTokenRequest("expired-token");
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("ada@example.com")
                .role(Role.OWNER)
                .build();
        RefreshToken expiredToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .tokenHash("hashed-token")
                .expiresAt(Instant.now().minusSeconds(3600))
                .revoked(false)
                .build();

        when(jwtService.hashToken("expired-token")).thenReturn("hashed-token");
        when(refreshTokenRepository.findByTokenHash("hashed-token")).thenReturn(Optional.of(expiredToken));

        assertThatThrownBy(() -> authService.refresh(request)).isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void refresh_withValidToken_rotatesTokenAndReturnsNewPair() {
        RefreshTokenRequest request = new RefreshTokenRequest("valid-token");
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("ada@example.com")
                .role(Role.OWNER)
                .build();
        RefreshToken validToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .tokenHash("hashed-token")
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();

        when(jwtService.hashToken("valid-token")).thenReturn("hashed-token");
        when(refreshTokenRepository.findByTokenHash("hashed-token")).thenReturn(Optional.of(validToken));
        when(jwtService.generateAccessToken(user)).thenReturn("new-access-token");
        when(jwtService.generateRawRefreshToken()).thenReturn("new-raw-refresh-token");
        when(jwtService.hashToken("new-raw-refresh-token")).thenReturn("new-hashed-refresh-token");
        when(userMapper.toResponse(user))
                .thenReturn(new UserResponse(user.getId(), user.getEmail(), "Ada Lovelace", Role.OWNER, Instant.now()));

        AuthResponse response = authService.refresh(request);

        assertThat(response.accessToken()).isEqualTo("new-access-token");
        assertThat(response.refreshToken()).isEqualTo("new-raw-refresh-token");
        assertThat(validToken.isRevoked()).isTrue();
        verify(refreshTokenRepository, times(2)).save(any(RefreshToken.class));
    }

    @Test
    void logout_withKnownToken_revokesIt() {
        RefreshTokenRequest request = new RefreshTokenRequest("known-token");
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("ada@example.com")
                .role(Role.OWNER)
                .build();
        RefreshToken token = RefreshToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .tokenHash("hashed-token")
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();

        when(jwtService.hashToken("known-token")).thenReturn("hashed-token");
        when(refreshTokenRepository.findByTokenHash("hashed-token")).thenReturn(Optional.of(token));

        authService.logout(request);

        assertThat(token.isRevoked()).isTrue();
        verify(refreshTokenRepository).save(token);
    }
}
