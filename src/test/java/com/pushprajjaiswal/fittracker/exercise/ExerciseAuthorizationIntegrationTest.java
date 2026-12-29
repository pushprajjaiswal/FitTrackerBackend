package com.pushprajjaiswal.fittracker.exercise;

import static org.assertj.core.api.Assertions.assertThat;

import com.pushprajjaiswal.fittracker.auth.dto.AuthResponse;
import com.pushprajjaiswal.fittracker.auth.dto.LoginRequest;
import com.pushprajjaiswal.fittracker.auth.dto.RegisterRequest;
import com.pushprajjaiswal.fittracker.common.response.ApiResponse;
import com.pushprajjaiswal.fittracker.exercise.dto.CreateExerciseRequest;
import com.pushprajjaiswal.fittracker.exercise.dto.ExerciseResponse;
import com.pushprajjaiswal.fittracker.exercise.enums.MuscleGroup;
import com.pushprajjaiswal.fittracker.support.AbstractIntegrationTest;
import com.pushprajjaiswal.fittracker.user.entity.User;
import com.pushprajjaiswal.fittracker.user.enums.Role;
import com.pushprajjaiswal.fittracker.user.repository.UserRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Proves {@code @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")} on
 * {@code ExerciseController.create} against the real, running security
 * config - not a mocked {@code Authentication}. A unit test that stubs a
 * principal with a given role would only prove the annotation exists and
 * parses; it would not prove {@code @EnableMethodSecurity} is actually wired
 * up, that the JWT's {@code role} claim actually reaches the authority Spring
 * Security checks, or that the check applies to this specific method and not
 * some other one - which is exactly the class of thing this session's
 * Testcontainers work exists to catch instead of assume.
 *
 * <p>Every self-registered user today is issued {@link Role#OWNER} (see
 * {@code AuthServiceImpl.register}), so there is no API path yet to obtain a
 * lower-privileged token. {@link #createExercise_asMember_isForbidden()}
 * works around that the only honest way available: it persists a
 * {@code MEMBER} user directly through {@link UserRepository}, with a real
 * BCrypt hash from the real {@link PasswordEncoder} bean, then logs in
 * through the actual {@code /auth/login} endpoint to obtain a real,
 * normally-issued JWT for that role. From that point on the request goes
 * through the exact same path a real MEMBER user's request would.
 */
class ExerciseAuthorizationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static final ParameterizedTypeReference<ApiResponse<AuthResponse>> AUTH_RESPONSE =
            new ParameterizedTypeReference<>() {};

    private static final ParameterizedTypeReference<ApiResponse<ExerciseResponse>> EXERCISE_RESPONSE =
            new ParameterizedTypeReference<>() {};

    private String registerAndGetAccessToken() {
        RegisterRequest request = new RegisterRequest(
                "Owner User", "owner-" + UUID.randomUUID() + "@example.com", "password123");
        ResponseEntity<ApiResponse<AuthResponse>> response = restTemplate.exchange(
                "/api/v1/auth/register", HttpMethod.POST, new HttpEntity<>(request), AUTH_RESPONSE);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody().data().accessToken();
    }

    /**
     * Bypasses {@code /auth/register}, which only ever issues {@code OWNER},
     * to obtain a genuine token for a role no endpoint can hand out yet.
     */
    private String createUserWithRoleAndGetAccessToken(Role role) {
        String email = "member-" + UUID.randomUUID() + "@example.com";
        String rawPassword = "password123";

        User user = User.builder()
                .fullName("Role Test User")
                .email(email)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .role(role)
                .active(true)
                .build();
        userRepository.save(user);

        ResponseEntity<ApiResponse<AuthResponse>> response = restTemplate.exchange(
                "/api/v1/auth/login",
                HttpMethod.POST,
                new HttpEntity<>(new LoginRequest(email, rawPassword)),
                AUTH_RESPONSE);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody().data().accessToken();
    }

    private ResponseEntity<ApiResponse<ExerciseResponse>> createExerciseAs(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        if (accessToken != null) {
            headers.setBearerAuth(accessToken);
        }
        CreateExerciseRequest request = new CreateExerciseRequest(
                "Test Exercise " + UUID.randomUUID(), MuscleGroup.CHEST, "Barbell", null);

        return restTemplate.exchange(
                "/api/v1/exercises", HttpMethod.POST, new HttpEntity<>(request, headers), EXERCISE_RESPONSE);
    }

    @Test
    void createExercise_asOwner_succeeds() {
        String accessToken = registerAndGetAccessToken();

        ResponseEntity<ApiResponse<ExerciseResponse>> response = createExerciseAs(accessToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().data().muscleGroup()).isEqualTo(MuscleGroup.CHEST);
    }

    @Test
    void createExercise_asAdmin_succeeds() {
        String accessToken = createUserWithRoleAndGetAccessToken(Role.ADMIN);

        ResponseEntity<ApiResponse<ExerciseResponse>> response = createExerciseAs(accessToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void createExercise_asMember_isForbidden() {
        String accessToken = createUserWithRoleAndGetAccessToken(Role.MEMBER);

        ResponseEntity<ApiResponse<ExerciseResponse>> response = createExerciseAs(accessToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void createExercise_asTrainer_isForbidden() {
        String accessToken = createUserWithRoleAndGetAccessToken(Role.TRAINER);

        ResponseEntity<ApiResponse<ExerciseResponse>> response = createExerciseAs(accessToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void createExercise_unauthenticated_isUnauthorized() {
        ResponseEntity<ApiResponse<ExerciseResponse>> response = createExerciseAs(null);

        // No token reaches the @PreAuthorize check at all - it's rejected
        // earlier, by SecurityConfig's .anyRequest().authenticated(), as 401
        // rather than 403.
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void searchExercises_asMember_stillWorks() {
        // The restriction is scoped to create(), not the whole controller -
        // reading the shared catalog must stay open to every authenticated role.
        String accessToken = createUserWithRoleAndGetAccessToken(Role.MEMBER);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        ResponseEntity<String> response = restTemplate.exchange(
                "/api/v1/exercises", HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
