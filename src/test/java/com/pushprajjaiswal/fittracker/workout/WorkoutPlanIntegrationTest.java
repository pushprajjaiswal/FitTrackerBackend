package com.pushprajjaiswal.fittracker.workout;

import static org.assertj.core.api.Assertions.assertThat;

import com.pushprajjaiswal.fittracker.auth.dto.AuthResponse;
import com.pushprajjaiswal.fittracker.auth.dto.RegisterRequest;
import com.pushprajjaiswal.fittracker.common.response.ApiResponse;
import com.pushprajjaiswal.fittracker.support.AbstractIntegrationTest;
import com.pushprajjaiswal.fittracker.workout.dto.ReplaceWorkoutPlanRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanDayRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutPlanResponse;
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
 * Proves the calendar-ordering fix against a real, Hibernate-persisted
 * {@code @OneToMany} collection - not the plain in-memory {@code ArrayList}
 * a unit test builds by hand. {@code WorkoutPlanServiceImplTest} already
 * proves the *service* sorts before handing off to the mapper; what only a
 * real database can confirm is that sorting the actual persistent collection
 * in place behaves the same way, round-trips through a save, and comes back
 * from a fresh {@code GET} still in order.
 */
class WorkoutPlanIntegrationTest extends AbstractIntegrationTest {

    private static final ParameterizedTypeReference<ApiResponse<AuthResponse>> AUTH_RESPONSE =
            new ParameterizedTypeReference<>() {};

    private static final ParameterizedTypeReference<ApiResponse<WorkoutPlanResponse>> PLAN_RESPONSE =
            new ParameterizedTypeReference<>() {};

    private String registerAndGetAccessToken() {
        RegisterRequest request = new RegisterRequest(
                "Plan Order Test User", "planorder-" + UUID.randomUUID() + "@example.com", "password123");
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

    @Test
    void replaceThenGetActivePlan_returnsDaysInCalendarOrderEvenThoughSubmittedOutOfOrder() {
        String accessToken = registerAndGetAccessToken();

        // Deliberately out of calendar order, and with no exercises on any
        // day - this test is about day ordering, not exercise content.
        ReplaceWorkoutPlanRequest request = new ReplaceWorkoutPlanRequest(
                "Out Of Order Plan",
                List.of(
                        new WorkoutPlanDayRequest(DayOfWeek.SATURDAY, true, "Rest", null, List.of()),
                        new WorkoutPlanDayRequest(DayOfWeek.MONDAY, false, "Push", null, List.of()),
                        new WorkoutPlanDayRequest(DayOfWeek.THURSDAY, false, "Pull", null, List.of()),
                        new WorkoutPlanDayRequest(DayOfWeek.TUESDAY, false, "Legs", null, List.of())));

        ResponseEntity<ApiResponse<WorkoutPlanResponse>> replaceResponse = restTemplate.exchange(
                "/api/v1/workout-plans/active",
                HttpMethod.PUT,
                new HttpEntity<>(request, authHeaders(accessToken)),
                PLAN_RESPONSE);

        assertThat(replaceResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(dayOrderOf(replaceResponse))
                .containsExactly(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY);

        // The real regression check: a *fresh* read, in a new request, after
        // the plan has round-tripped through a save - not just the response
        // to the write itself.
        ResponseEntity<ApiResponse<WorkoutPlanResponse>> getResponse = restTemplate.exchange(
                "/api/v1/workout-plans/active",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders(accessToken)),
                PLAN_RESPONSE);

        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(dayOrderOf(getResponse))
                .containsExactly(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY);
    }

    private List<DayOfWeek> dayOrderOf(ResponseEntity<ApiResponse<WorkoutPlanResponse>> response) {
        return response.getBody().data().days().stream().map(day -> day.dayOfWeek()).toList();
    }
}
