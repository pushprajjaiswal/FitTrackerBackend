package com.pushprajjaiswal.fittracker.workout;

import static org.assertj.core.api.Assertions.assertThat;

import com.pushprajjaiswal.fittracker.auth.dto.AuthResponse;
import com.pushprajjaiswal.fittracker.auth.dto.RegisterRequest;
import com.pushprajjaiswal.fittracker.common.response.ApiResponse;
import com.pushprajjaiswal.fittracker.support.AbstractIntegrationTest;
import com.pushprajjaiswal.fittracker.workout.dto.ReplaceWorkoutPlanRequest;
import com.pushprajjaiswal.fittracker.workout.dto.StartWorkoutSessionRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanDayRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanResponse;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutSessionResponse;
import com.pushprajjaiswal.fittracker.workout.enums.WorkoutSessionStatus;
import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Exercises {@code PATCH /workout-sessions/{id}/cancel} against the real
 * stack: real auth, a real plan, a real started session, ending with a
 * *separate* {@code GET} request to prove the {@code ABANDONED} status
 * actually persisted rather than only appearing in the PATCH's own response.
 */
class WorkoutSessionCancelIntegrationTest extends AbstractIntegrationTest {

    private static final ParameterizedTypeReference<ApiResponse<AuthResponse>> AUTH_RESPONSE =
            new ParameterizedTypeReference<>() {};

    private static final ParameterizedTypeReference<ApiResponse<WorkoutPlanResponse>> PLAN_RESPONSE =
            new ParameterizedTypeReference<>() {};

    private static final ParameterizedTypeReference<ApiResponse<WorkoutSessionResponse>> SESSION_RESPONSE =
            new ParameterizedTypeReference<>() {};

    private String registerAndGetAccessToken() {
        RegisterRequest request = new RegisterRequest(
                "Cancel Test User", "cancel-" + UUID.randomUUID() + "@example.com", "password123");
        ResponseEntity<ApiResponse<AuthResponse>> response = restTemplate.exchange(
                "/api/v1/auth/register", HttpMethod.POST, new HttpEntity<>(request), AUTH_RESPONSE);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody().data().accessToken();
    }

    private HttpHeaders authHeaders(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        return headers;
    }

    private UUID createPlanAndGetADayId(String accessToken) {
        ReplaceWorkoutPlanRequest request = new ReplaceWorkoutPlanRequest(
                "Cancel Test Plan",
                List.of(new WorkoutPlanDayRequest(DayOfWeek.MONDAY, false, "Push", null, List.of())));

        ResponseEntity<ApiResponse<WorkoutPlanResponse>> response = restTemplate.exchange(
                "/api/v1/workout-plans/active",
                HttpMethod.PUT,
                new HttpEntity<>(request, authHeaders(accessToken)),
                PLAN_RESPONSE);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody().data().days().get(0).id();
    }

    @Test
    void cancelSession_thenGetById_showsAbandonedNotActive() {
        String accessToken = registerAndGetAccessToken();
        UUID dayId = createPlanAndGetADayId(accessToken);

        ResponseEntity<ApiResponse<WorkoutSessionResponse>> startResponse = restTemplate.exchange(
                "/api/v1/workout-sessions",
                HttpMethod.POST,
                new HttpEntity<>(new StartWorkoutSessionRequest(dayId), authHeaders(accessToken)),
                SESSION_RESPONSE);
        assertThat(startResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        UUID sessionId = startResponse.getBody().data().id();

        ResponseEntity<ApiResponse<WorkoutSessionResponse>> cancelResponse = restTemplate.exchange(
                "/api/v1/workout-sessions/" + sessionId + "/cancel",
                HttpMethod.PATCH,
                new HttpEntity<>(authHeaders(accessToken)),
                SESSION_RESPONSE);
        assertThat(cancelResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(cancelResponse.getBody().data().status()).isEqualTo(WorkoutSessionStatus.ABANDONED);
        assertThat(cancelResponse.getBody().data().finishedAt()).isNotNull();

        // The regression check: a fresh read, in a new request, confirms
        // this actually persisted rather than only shaping the PATCH response.
        ResponseEntity<ApiResponse<WorkoutSessionResponse>> getResponse = restTemplate.exchange(
                "/api/v1/workout-sessions/" + sessionId,
                HttpMethod.GET,
                new HttpEntity<>(authHeaders(accessToken)),
                SESSION_RESPONSE);
        assertThat(getResponse.getBody().data().status()).isEqualTo(WorkoutSessionStatus.ABANDONED);
    }

    @Test
    void cancelSession_calledTwice_secondCallIsRejected() {
        String accessToken = registerAndGetAccessToken();
        UUID dayId = createPlanAndGetADayId(accessToken);

        ResponseEntity<ApiResponse<WorkoutSessionResponse>> startResponse = restTemplate.exchange(
                "/api/v1/workout-sessions",
                HttpMethod.POST,
                new HttpEntity<>(new StartWorkoutSessionRequest(dayId), authHeaders(accessToken)),
                SESSION_RESPONSE);
        UUID sessionId = startResponse.getBody().data().id();

        String cancelUrl = "/api/v1/workout-sessions/" + sessionId + "/cancel";
        ResponseEntity<ApiResponse<WorkoutSessionResponse>> first = restTemplate.exchange(
                cancelUrl, HttpMethod.PATCH, new HttpEntity<>(authHeaders(accessToken)), SESSION_RESPONSE);
        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<ApiResponse<WorkoutSessionResponse>> second = restTemplate.exchange(
                cancelUrl, HttpMethod.PATCH, new HttpEntity<>(authHeaders(accessToken)), SESSION_RESPONSE);
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
}
