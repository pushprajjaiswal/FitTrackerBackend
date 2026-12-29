package com.pushprajjaiswal.fittracker.progress.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pushprajjaiswal.fittracker.common.exception.BadRequestException;
import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.progress.dto.LogWeightRequest;
import com.pushprajjaiswal.fittracker.progress.dto.WeightLogResponse;
import com.pushprajjaiswal.fittracker.progress.dto.WeightTrendResponse;
import com.pushprajjaiswal.fittracker.progress.entity.WeightLog;
import com.pushprajjaiswal.fittracker.progress.mapper.WeightLogMapper;
import com.pushprajjaiswal.fittracker.progress.repository.WeightLogRepository;
import com.pushprajjaiswal.fittracker.progress.service.impl.WeightLogServiceImpl;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WeightLogServiceImplTest {

    @Mock
    private WeightLogRepository weightLogRepository;

    @Mock
    private WeightLogMapper weightLogMapper;

    private WeightLogServiceImpl weightLogService;

    private final UUID userId = UUID.randomUUID();

    /** "Today" is pinned so date-boundary behaviour never depends on when the suite runs. */
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 15);

    private final Clock fixedClock = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        weightLogService = new WeightLogServiceImpl(weightLogRepository, weightLogMapper, fixedClock);
    }

    private WeightLog entry(LocalDate on, String kg) {
        return WeightLog.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .loggedOn(on)
                .weightKg(new BigDecimal(kg))
                .build();
    }

    @Test
    void logWeight_withNoExistingEntry_createsOne() {
        LogWeightRequest request = new LogWeightRequest(TODAY, new BigDecimal("82.50"), "morning");
        when(weightLogRepository.findByUserIdAndLoggedOn(userId, TODAY)).thenReturn(Optional.empty());
        when(weightLogRepository.save(any(WeightLog.class))).thenAnswer(inv -> inv.getArgument(0));
        when(weightLogMapper.toResponse(any(WeightLog.class)))
                .thenReturn(new WeightLogResponse(UUID.randomUUID(), TODAY, new BigDecimal("82.50"), "morning"));

        weightLogService.logWeight(userId, request);

        ArgumentCaptor<WeightLog> saved = ArgumentCaptor.forClass(WeightLog.class);
        verify(weightLogRepository).save(saved.capture());
        assertThat(saved.getValue().getUserId()).isEqualTo(userId);
        assertThat(saved.getValue().getLoggedOn()).isEqualTo(TODAY);
        assertThat(saved.getValue().getWeightKg()).isEqualByComparingTo("82.50");
    }

    @Test
    void logWeight_forADayAlreadyLogged_updatesInsteadOfCreatingASecondEntry() {
        WeightLog existing = entry(TODAY, "83.00");
        LogWeightRequest request = new LogWeightRequest(TODAY, new BigDecimal("82.10"), null);

        when(weightLogRepository.findByUserIdAndLoggedOn(userId, TODAY)).thenReturn(Optional.of(existing));
        when(weightLogRepository.save(any(WeightLog.class))).thenAnswer(inv -> inv.getArgument(0));
        when(weightLogMapper.toResponse(any(WeightLog.class)))
                .thenReturn(new WeightLogResponse(existing.getId(), TODAY, new BigDecimal("82.10"), null));

        weightLogService.logWeight(userId, request);

        ArgumentCaptor<WeightLog> saved = ArgumentCaptor.forClass(WeightLog.class);
        verify(weightLogRepository).save(saved.capture());
        // Same row, corrected value - not a new id.
        assertThat(saved.getValue().getId()).isEqualTo(existing.getId());
        assertThat(saved.getValue().getWeightKg()).isEqualByComparingTo("82.10");
    }

    @Test
    void logWeight_forTomorrow_isAllowedForTimezonesAheadOfUtc() {
        LogWeightRequest request = new LogWeightRequest(TODAY.plusDays(1), new BigDecimal("80.0"), null);
        when(weightLogRepository.findByUserIdAndLoggedOn(userId, TODAY.plusDays(1)))
                .thenReturn(Optional.empty());
        when(weightLogRepository.save(any(WeightLog.class))).thenAnswer(inv -> inv.getArgument(0));
        when(weightLogMapper.toResponse(any(WeightLog.class)))
                .thenReturn(new WeightLogResponse(UUID.randomUUID(), TODAY.plusDays(1), new BigDecimal("80.0"), null));

        weightLogService.logWeight(userId, request);

        verify(weightLogRepository).save(any(WeightLog.class));
    }

    @Test
    void logWeight_forAGenuinelyFutureDate_throwsBadRequest() {
        LogWeightRequest request = new LogWeightRequest(TODAY.plusDays(5), new BigDecimal("80.0"), null);

        assertThatThrownBy(() -> weightLogService.logWeight(userId, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("future date");

        verify(weightLogRepository, never()).save(any());
    }

    @Test
    void getRange_withNoBounds_defaultsToTheLast90Days() {
        when(weightLogRepository.findByUserIdAndLoggedOnBetweenOrderByLoggedOnAsc(any(), any(), any()))
                .thenReturn(List.of());

        weightLogService.getRange(userId, null, null);

        verify(weightLogRepository)
                .findByUserIdAndLoggedOnBetweenOrderByLoggedOnAsc(
                        eq(userId), eq(TODAY.minusDays(90)), eq(TODAY));
    }

    @Test
    void getRange_withFromAfterTo_throwsBadRequest() {
        assertThatThrownBy(() ->
                        weightLogService.getRange(userId, LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 1)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("'from' must not be after 'to'");
    }

    @Test
    void getTrend_computesChangeFromEarliestToLatest() {
        when(weightLogRepository.findByUserIdAndLoggedOnBetweenOrderByLoggedOnAsc(any(), any(), any()))
                .thenReturn(List.of(
                        entry(TODAY.minusDays(20), "85.00"),
                        entry(TODAY.minusDays(10), "86.50"),
                        entry(TODAY, "82.25")));

        WeightTrendResponse trend = weightLogService.getTrend(userId, null, null);

        assertThat(trend.latestWeightKg()).isEqualByComparingTo("82.25");
        assertThat(trend.earliestWeightKg()).isEqualByComparingTo("85.00");
        // Negative change means weight lost over the window.
        assertThat(trend.change()).isEqualByComparingTo("-2.75");
        assertThat(trend.minWeightKg()).isEqualByComparingTo("82.25");
        assertThat(trend.maxWeightKg()).isEqualByComparingTo("86.50");
        assertThat(trend.entryCount()).isEqualTo(3);
    }

    @Test
    void getTrend_withNoEntries_returnsEmptyRatherThanZeros() {
        when(weightLogRepository.findByUserIdAndLoggedOnBetweenOrderByLoggedOnAsc(any(), any(), any()))
                .thenReturn(List.of());

        WeightTrendResponse trend = weightLogService.getTrend(userId, null, null);

        assertThat(trend.latestWeightKg()).isNull();
        assertThat(trend.change()).isNull();
        assertThat(trend.entryCount()).isZero();
    }

    @Test
    void delete_forEntryOwnedByAnotherUser_throwsResourceNotFoundException() {
        WeightLog otherUsersEntry = WeightLog.builder()
                .id(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .loggedOn(TODAY)
                .weightKg(new BigDecimal("80.0"))
                .build();
        when(weightLogRepository.findById(otherUsersEntry.getId())).thenReturn(Optional.of(otherUsersEntry));

        assertThatThrownBy(() -> weightLogService.delete(userId, otherUsersEntry.getId()))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(weightLogRepository, never()).delete(any());
    }

    @Test
    void delete_forOwnEntry_removesIt() {
        WeightLog own = entry(TODAY, "80.0");
        when(weightLogRepository.findById(own.getId())).thenReturn(Optional.of(own));

        weightLogService.delete(userId, own.getId());

        verify(weightLogRepository).delete(own);
    }
}
