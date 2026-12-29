package com.pushprajjaiswal.fittracker.exercise;

import static org.assertj.core.api.Assertions.assertThat;

import com.pushprajjaiswal.fittracker.auth.dto.AuthResponse;
import com.pushprajjaiswal.fittracker.auth.dto.RegisterRequest;
import com.pushprajjaiswal.fittracker.common.response.ApiResponse;
import com.pushprajjaiswal.fittracker.exercise.dto.CreateExerciseRequest;
import com.pushprajjaiswal.fittracker.exercise.dto.ExerciseResponse;
import com.pushprajjaiswal.fittracker.exercise.enums.MuscleGroup;
import com.pushprajjaiswal.fittracker.support.AbstractIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Proves the duplicate-name fix against the real {@code ux_exercises_name}
 * unique index (V3), not a mocked {@code DataIntegrityViolationException}.
 * The original defect was specifically that this constraint firing surfaced
 * as an unhandled 500 - a fact only a real database can confirm or refute.
 * A mock can prove the {@code catch} block translates the right exception
 * type; only Postgres can prove the constraint actually throws that type in
 * the first place, and with the right SQLSTATE, in this Hibernate version,
 * on this driver.
 */
class ExerciseCatalogIntegrationTest extends AbstractIntegrationTest {

    private static final ParameterizedTypeReference<ApiResponse<AuthResponse>> AUTH_RESPONSE =
            new ParameterizedTypeReference<>() {};

    private static final ParameterizedTypeReference<ApiResponse<ExerciseResponse>> EXERCISE_RESPONSE =
            new ParameterizedTypeReference<>() {};

    private String registerAndGetAccessToken() {
        RegisterRequest request = new RegisterRequest(
                "Catalog Test User", "catalog-" + UUID.randomUUID() + "@example.com", "password123");
        ResponseEntity<ApiResponse<AuthResponse>> response = restTemplate.exchange(
                "/api/v1/auth/register", HttpMethod.POST, new HttpEntity<>(request), AUTH_RESPONSE);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody().data().accessToken();
    }

    private ResponseEntity<ApiResponse<ExerciseResponse>> createExercise(String accessToken, String name) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        CreateExerciseRequest request = new CreateExerciseRequest(name, MuscleGroup.BACK, "Cable", null);

        return restTemplate.exchange(
                "/api/v1/exercises", HttpMethod.POST, new HttpEntity<>(request, headers), EXERCISE_RESPONSE);
    }

    @Test
    void createExercise_withAnAlreadyTakenName_returns409NotAServerError() {
        String accessToken = registerAndGetAccessToken();
        String name = "Cable Row " + UUID.randomUUID();

        ResponseEntity<ApiResponse<ExerciseResponse>> first = createExercise(accessToken, name);
        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        ResponseEntity<ApiResponse<ExerciseResponse>> second = createExercise(accessToken, name);
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(second.getBody().message()).contains("already exists");
    }

    @Test
    void createExercise_withNameDifferingOnlyByCase_stillReturns409() {
        // ux_exercises_name is a case-insensitive index (LOWER(name)); the
        // application-level existsByNameIgnoreCase check must agree with it,
        // or a same-name-different-case request would slip past the early
        // check and hit the constraint as an unhandled 500.
        String accessToken = registerAndGetAccessToken();
        String name = "Deadlift " + UUID.randomUUID();

        ResponseEntity<ApiResponse<ExerciseResponse>> first = createExercise(accessToken, name);
        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        ResponseEntity<ApiResponse<ExerciseResponse>> second = createExercise(accessToken, name.toUpperCase());
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
