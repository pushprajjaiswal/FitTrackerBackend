package com.pushprajjaiswal.fittracker.progress.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pushprajjaiswal.fittracker.common.exception.BadRequestException;
import com.pushprajjaiswal.fittracker.common.exception.GlobalExceptionHandler;
import com.pushprajjaiswal.fittracker.progress.dto.LogWeightRequest;
import com.pushprajjaiswal.fittracker.progress.dto.WeightLogResponse;
import com.pushprajjaiswal.fittracker.progress.service.WeightLogService;
import com.pushprajjaiswal.fittracker.security.JwtUserPrincipal;
import com.pushprajjaiswal.fittracker.security.jwt.JwtAuthenticationFilter;
import com.pushprajjaiswal.fittracker.user.enums.Role;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Covers the HTTP contract of the progress endpoints, and with it the two
 * {@link GlobalExceptionHandler} paths that turn an unreadable body or an
 * unconvertible path variable into a 400 instead of a 500.
 *
 * <p>{@code addFilters = false} because {@code @WebMvcTest} does not load
 * {@code SecurityConfig}; without it Spring Boot's default CSRF protection
 * rejects every POST here with a 403 before the controller is reached.
 */
@WebMvcTest(WeightLogController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class WeightLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WeightLogService weightLogService;

    /**
     * A {@code Filter} bean is part of the {@code @WebMvcTest} slice even
     * with {@code addFilters = false}, so it still has to be constructible -
     * and the real one needs {@code JwtService}, which the slice omits.
     */
    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * The security filter chain is switched off for this slice, so nothing
     * populates the principal that {@code @AuthenticationPrincipal} reads.
     * Setting it directly keeps these tests about the HTTP contract rather
     * than about authentication, which {@code JwtServiceTest} already covers.
     */
    @BeforeEach
    void authenticate() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(
                        new JwtUserPrincipal(UUID.randomUUID(), "test@example.com", Role.OWNER), null, List.of()));
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void logWeight_withValidPayload_returns200() throws Exception {
        when(weightLogService.logWeight(any(), any(LogWeightRequest.class)))
                .thenReturn(new WeightLogResponse(
                        UUID.randomUUID(), LocalDate.of(2026, 8, 24), new BigDecimal("81.50"), null));

        mockMvc.perform(post("/api/v1/weight-logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loggedOn\":\"2026-08-24\",\"weightKg\":81.50}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.weightKg").value(81.50));
    }

    @Test
    void logWeight_belowTheMinimumWeight_returns400WithFieldDetail() throws Exception {
        mockMvc.perform(post("/api/v1/weight-logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loggedOn\":\"2026-08-24\",\"weightKg\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors[0].field").value("weightKg"));
    }

    @Test
    void logWeight_withAnUnparseableDate_returns400NotServerError() throws Exception {
        mockMvc.perform(post("/api/v1/weight-logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loggedOn\":\"2026-08-24 84.30\",\"weightKg\":80}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("'loggedOn' has an invalid value for its type."));
    }

    @Test
    void logWeight_withBrokenJson_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/weight-logs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loggedOn\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is malformed or missing."));
    }

    @Test
    void getRange_whenServiceRejectsTheRange_returns400() throws Exception {
        when(weightLogService.getRange(any(), eq(LocalDate.of(2026, 9, 1)), eq(LocalDate.of(2026, 8, 1))))
                .thenThrow(new BadRequestException("'from' must not be after 'to'."));

        mockMvc.perform(get("/api/v1/weight-logs").param("from", "2026-09-01").param("to", "2026-08-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("'from' must not be after 'to'."));
    }

    @Test
    void getRange_withAMalformedDateParam_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/weight-logs").param("from", "not-a-date"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("from"));
    }
}
