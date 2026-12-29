package com.pushprajjaiswal.fittracker.hydration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pushprajjaiswal.fittracker.common.exception.BadRequestException;
import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.hydration.dto.AddWaterRequest;
import com.pushprajjaiswal.fittracker.hydration.dto.DailyWaterResponse;
import com.pushprajjaiswal.fittracker.hydration.dto.UpdateWaterGoalRequest;
import com.pushprajjaiswal.fittracker.hydration.dto.WaterHistoryEntry;
import com.pushprajjaiswal.fittracker.hydration.entity.WaterLog;
import com.pushprajjaiswal.fittracker.hydration.repository.DailyWaterTotal;
import com.pushprajjaiswal.fittracker.hydration.repository.WaterLogRepository;
import com.pushprajjaiswal.fittracker.hydration.service.impl.WaterLogServiceImpl;
import com.pushprajjaiswal.fittracker.user.entity.User;
import com.pushprajjaiswal.fittracker.user.repository.UserRepository;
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
class WaterLogServiceImplTest {

    @Mock
    private WaterLogRepository waterLogRepository;

    @Mock
    private UserRepository userRepository;

    private WaterLogServiceImpl waterLogService;

    private final UUID userId = UUID.randomUUID();

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 15);

    private final Clock fixedClock = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        waterLogService = new WaterLogServiceImpl(waterLogRepository, userRepository, fixedClock);
        lenient()
                .when(userRepository.findById(userId))
                .thenReturn(Optional.of(
                        User.builder().id(userId).dailyWaterGoalMl(3000).build()));
        lenient()
                .when(waterLogRepository.findByUserIdAndLoggedOnOrderByCreatedAtDesc(any(), any()))
                .thenReturn(List.of());
        lenient().when(waterLogRepository.sumForDate(any(), any())).thenReturn(0L);
    }

    private DailyWaterTotal total(LocalDate day, long ml, long count) {
        return new DailyWaterTotal() {
            @Override
            public LocalDate getLoggedOn() {
                return day;
            }

            @Override
            public long getTotalMl() {
                return ml;
            }

            @Override
            public long getEntryCount() {
                return count;
            }
        };
    }

    @Test
    void addWater_withNoDate_logsAgainstToday() {
        waterLogService.addWater(userId, new AddWaterRequest(null, 250));

        ArgumentCaptor<WaterLog> saved = ArgumentCaptor.forClass(WaterLog.class);
        verify(waterLogRepository).save(saved.capture());
        assertThat(saved.getValue().getLoggedOn()).isEqualTo(TODAY);
        assertThat(saved.getValue().getAmountMl()).isEqualTo(250);
        assertThat(saved.getValue().getUserId()).isEqualTo(userId);
    }

    @Test
    void addWater_appendsRatherThanReplacing() {
        // Unlike weight logging, a second entry on the same day is a second drink.
        waterLogService.addWater(userId, new AddWaterRequest(TODAY, 250));
        waterLogService.addWater(userId, new AddWaterRequest(TODAY, 500));

        verify(waterLogRepository, org.mockito.Mockito.times(2)).save(any(WaterLog.class));
    }

    @Test
    void addWater_forAGenuinelyFutureDate_throwsBadRequest() {
        assertThatThrownBy(() -> waterLogService.addWater(userId, new AddWaterRequest(TODAY.plusDays(5), 250)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("future date");

        verify(waterLogRepository, never()).save(any());
    }

    @Test
    void getDay_reportsProgressAgainstTheGoal() {
        when(waterLogRepository.sumForDate(userId, TODAY)).thenReturn(1500L);

        DailyWaterResponse day = waterLogService.getDay(userId, TODAY);

        assertThat(day.totalMl()).isEqualTo(1500);
        assertThat(day.goalMl()).isEqualTo(3000);
        assertThat(day.progressPercent()).isEqualTo(50);
        assertThat(day.goalReached()).isFalse();
    }

    @Test
    void getDay_overTheGoal_capsPercentButNotTheTotal() {
        when(waterLogRepository.sumForDate(userId, TODAY)).thenReturn(3600L);

        DailyWaterResponse day = waterLogService.getDay(userId, TODAY);

        assertThat(day.totalMl()).isEqualTo(3600);
        assertThat(day.progressPercent()).isEqualTo(100);
        assertThat(day.goalReached()).isTrue();
    }

    @Test
    void getHistory_fillsDaysThatHaveNoEntriesWithZero() {
        when(waterLogRepository.sumByDayBetween(userId, TODAY.minusDays(2), TODAY))
                .thenReturn(List.of(total(TODAY.minusDays(2), 3200, 4), total(TODAY, 1000, 2)));

        List<WaterHistoryEntry> history = waterLogService.getHistory(userId, TODAY.minusDays(2), TODAY);

        assertThat(history).hasSize(3);
        assertThat(history.get(0).totalMl()).isEqualTo(3200);
        assertThat(history.get(0).goalReached()).isTrue();
        // The middle day has nothing logged and must still appear, as a zero bar.
        assertThat(history.get(1).date()).isEqualTo(TODAY.minusDays(1));
        assertThat(history.get(1).totalMl()).isZero();
        assertThat(history.get(1).entryCount()).isZero();
        assertThat(history.get(2).totalMl()).isEqualTo(1000);
        assertThat(history.get(2).goalReached()).isFalse();
    }

    @Test
    void getHistory_withNoBounds_defaultsToThirtyDays() {
        when(waterLogRepository.sumByDayBetween(any(), any(), any())).thenReturn(List.of());

        List<WaterHistoryEntry> history = waterLogService.getHistory(userId, null, null);

        assertThat(history).hasSize(30);
        assertThat(history.get(0).date()).isEqualTo(TODAY.minusDays(29));
        assertThat(history.get(29).date()).isEqualTo(TODAY);
    }

    @Test
    void getHistory_withFromAfterTo_throwsBadRequest() {
        assertThatThrownBy(() -> waterLogService.getHistory(userId, TODAY, TODAY.minusDays(5)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("'from' must not be after 'to'");
    }

    @Test
    void getHistory_overTheMaximumWindow_throwsBadRequest() {
        assertThatThrownBy(() -> waterLogService.getHistory(userId, TODAY.minusDays(400), TODAY))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("must not exceed");
    }

    @Test
    void removeEntry_forEntryOwnedByAnotherUser_throwsResourceNotFoundException() {
        WaterLog otherUsers = WaterLog.builder()
                .id(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .loggedOn(TODAY)
                .amountMl(250)
                .build();
        when(waterLogRepository.findById(otherUsers.getId())).thenReturn(Optional.of(otherUsers));

        assertThatThrownBy(() -> waterLogService.removeEntry(userId, otherUsers.getId()))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(waterLogRepository, never()).delete(any());
    }

    @Test
    void removeEntry_returnsTheDayTheEntryBelongedTo_notToday() {
        WaterLog yesterdays = WaterLog.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .loggedOn(TODAY.minusDays(1))
                .amountMl(250)
                .build();
        when(waterLogRepository.findById(yesterdays.getId())).thenReturn(Optional.of(yesterdays));

        DailyWaterResponse response = waterLogService.removeEntry(userId, yesterdays.getId());

        verify(waterLogRepository).delete(yesterdays);
        assertThat(response.date()).isEqualTo(TODAY.minusDays(1));
    }

    @Test
    void updateGoal_persistsTheNewGoalAndReturnsTodayRecalculated() {
        when(waterLogRepository.sumForDate(userId, TODAY)).thenReturn(2000L);

        DailyWaterResponse response = waterLogService.updateGoal(userId, new UpdateWaterGoalRequest(4000));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getDailyWaterGoalMl()).isEqualTo(4000);
        assertThat(response.goalMl()).isEqualTo(4000);
        assertThat(response.progressPercent()).isEqualTo(50);
    }
}
