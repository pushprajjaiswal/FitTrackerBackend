package com.pushprajjaiswal.fittracker.dashboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.pushprajjaiswal.fittracker.dashboard.dto.DashboardResponse;
import com.pushprajjaiswal.fittracker.dashboard.service.impl.DashboardServiceImpl;
import com.pushprajjaiswal.fittracker.hydration.repository.WaterLogRepository;
import com.pushprajjaiswal.fittracker.nutrition.repository.DailyNutritionTotals;
import com.pushprajjaiswal.fittracker.nutrition.repository.MealRepository;
import com.pushprajjaiswal.fittracker.progress.entity.WeightLog;
import com.pushprajjaiswal.fittracker.progress.repository.WeightLogRepository;
import com.pushprajjaiswal.fittracker.user.entity.User;
import com.pushprajjaiswal.fittracker.user.repository.UserRepository;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlan;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlanDay;
import com.pushprajjaiswal.fittracker.workout.repository.WorkoutPlanRepository;
import com.pushprajjaiswal.fittracker.workout.repository.WorkoutSessionRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardServiceImplTest {

    @Mock
    private MealRepository mealRepository;

    @Mock
    private WorkoutPlanRepository workoutPlanRepository;

    @Mock
    private WorkoutSessionRepository workoutSessionRepository;

    @Mock
    private WeightLogRepository weightLogRepository;

    @Mock
    private WaterLogRepository waterLogRepository;

    @Mock
    private UserRepository userRepository;

    private DashboardServiceImpl dashboardService;

    private final UUID userId = UUID.randomUUID();

    /** A Wednesday, pinned so weekday-dependent assertions are stable. */
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 11);

    private final Clock fixedClock = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardServiceImpl(
                mealRepository,
                workoutPlanRepository,
                workoutSessionRepository,
                weightLogRepository,
                waterLogRepository,
                userRepository,
                fixedClock);
        stubEmptyDefaults();
    }

    /** Each test overrides only the slice it cares about. */
    private void stubEmptyDefaults() {
        lenient().when(mealRepository.sumMacrosForDate(any(), any())).thenReturn(totals(0, 0, 0, 0, 0));
        lenient().when(workoutPlanRepository.findByUserIdAndActiveTrue(any())).thenReturn(Optional.empty());
        lenient()
                .when(workoutSessionRepository.findByUserIdAndStatus(any(), any()))
                .thenReturn(Optional.empty());
        lenient()
                .when(workoutSessionRepository.findCompletedStartTimesSince(any(), any(), any()))
                .thenReturn(List.of());
        lenient()
                .when(weightLogRepository.findFirstByUserIdOrderByLoggedOnDesc(any()))
                .thenReturn(Optional.empty());
        lenient().when(waterLogRepository.sumForDate(any(), any())).thenReturn(0L);
        lenient()
                .when(userRepository.findById(any()))
                .thenReturn(Optional.of(
                        User.builder().id(userId).dailyWaterGoalMl(3000).build()));
    }

    private DailyNutritionTotals totals(long kcal, long protein, long carbs, long fat, long items) {
        return new DailyNutritionTotals() {
            @Override
            public long getKcal() {
                return kcal;
            }

            @Override
            public long getProtein() {
                return protein;
            }

            @Override
            public long getCarbs() {
                return carbs;
            }

            @Override
            public long getFat() {
                return fat;
            }

            @Override
            public long getItemCount() {
                return items;
            }
        };
    }

    private Instant startOf(LocalDate day) {
        return day.atStartOfDay(ZoneOffset.UTC).toInstant().plusSeconds(3600);
    }

    private WeightLog weight(LocalDate on, String kg) {
        return WeightLog.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .loggedOn(on)
                .weightKg(new BigDecimal(kg))
                .build();
    }

    @Test
    void getDashboard_withNoDate_usesToday() {
        DashboardResponse response = dashboardService.getDashboard(userId, null);

        assertThat(response.date()).isEqualTo(TODAY);
        assertThat(response.workout().dayOfWeek()).isEqualTo(DayOfWeek.WEDNESDAY);
    }

    @Test
    void getDashboard_forAUserWithNothingLogged_returnsZerosAndNulls() {
        DashboardResponse response = dashboardService.getDashboard(userId, TODAY);

        assertThat(response.nutrition().kcal()).isZero();
        assertThat(response.nutrition().itemCount()).isZero();
        assertThat(response.workout().planDayLabel()).isNull();
        assertThat(response.workout().restDay()).isFalse();
        assertThat(response.workout().currentStreakDays()).isZero();
        assertThat(response.weight().latestWeightKg()).isNull();
        assertThat(response.water().totalMl()).isZero();
        assertThat(response.water().goalMl()).isEqualTo(3000);
        assertThat(response.water().progressPercent()).isZero();
        assertThat(response.water().goalReached()).isFalse();
    }

    @Test
    void water_reportsProgressAgainstTheUsersGoal() {
        when(waterLogRepository.sumForDate(userId, TODAY)).thenReturn(1500L);

        DashboardResponse.Water water = dashboardService.getDashboard(userId, TODAY).water();

        assertThat(water.totalMl()).isEqualTo(1500);
        assertThat(water.progressPercent()).isEqualTo(50);
        assertThat(water.goalReached()).isFalse();
    }

    @Test
    void water_cappsProgressAtOneHundredPercentButKeepsTheRealTotal() {
        when(waterLogRepository.sumForDate(userId, TODAY)).thenReturn(4500L);

        DashboardResponse.Water water = dashboardService.getDashboard(userId, TODAY).water();

        assertThat(water.totalMl()).isEqualTo(4500);
        assertThat(water.progressPercent()).isEqualTo(100);
        assertThat(water.goalReached()).isTrue();
    }

    @Test
    void getDashboard_sumsTheDaysMacros() {
        when(mealRepository.sumMacrosForDate(userId, TODAY)).thenReturn(totals(2100, 155, 210, 70, 9));

        DashboardResponse.Nutrition nutrition =
                dashboardService.getDashboard(userId, TODAY).nutrition();

        assertThat(nutrition.kcal()).isEqualTo(2100);
        assertThat(nutrition.protein()).isEqualTo(155);
        assertThat(nutrition.itemCount()).isEqualTo(9);
    }

    @Test
    void getDashboard_picksThePlanDayMatchingTheWeekday() {
        WorkoutPlan plan = WorkoutPlan.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .days(List.of(
                        WorkoutPlanDay.builder()
                                .dayOfWeek(DayOfWeek.MONDAY)
                                .label("Push")
                                .build(),
                        WorkoutPlanDay.builder()
                                .dayOfWeek(DayOfWeek.WEDNESDAY)
                                .label("Pull")
                                .restDay(false)
                                .build()))
                .build();
        when(workoutPlanRepository.findByUserIdAndActiveTrue(userId)).thenReturn(Optional.of(plan));

        DashboardResponse.Workout workout =
                dashboardService.getDashboard(userId, TODAY).workout();

        assertThat(workout.planDayLabel()).isEqualTo("Pull");
        assertThat(workout.restDay()).isFalse();
    }

    @Test
    void streak_countsConsecutiveDaysEndingToday() {
        when(workoutSessionRepository.findCompletedStartTimesSince(any(), any(), any()))
                .thenReturn(List.of(startOf(TODAY), startOf(TODAY.minusDays(1)), startOf(TODAY.minusDays(2))));

        DashboardResponse.Workout workout =
                dashboardService.getDashboard(userId, TODAY).workout();

        assertThat(workout.currentStreakDays()).isEqualTo(3);
        assertThat(workout.completedToday()).isTrue();
    }

    @Test
    void streak_survivesTodayNotBeingLoggedYet() {
        // Yesterday and the day before are done; today has not happened yet.
        when(workoutSessionRepository.findCompletedStartTimesSince(any(), any(), any()))
                .thenReturn(List.of(startOf(TODAY.minusDays(1)), startOf(TODAY.minusDays(2))));

        DashboardResponse.Workout workout =
                dashboardService.getDashboard(userId, TODAY).workout();

        assertThat(workout.currentStreakDays()).isEqualTo(2);
        assertThat(workout.completedToday()).isFalse();
    }

    @Test
    void streak_isBrokenByAFullMissedDay() {
        // Nothing yesterday or today, so the run two days ago does not count.
        when(workoutSessionRepository.findCompletedStartTimesSince(any(), any(), any()))
                .thenReturn(List.of(startOf(TODAY.minusDays(2)), startOf(TODAY.minusDays(3))));

        assertThat(dashboardService.getDashboard(userId, TODAY).workout().currentStreakDays())
                .isZero();
    }

    @Test
    void sessionsLast7Days_countsARollingWindowNotACalendarWeek() {
        when(workoutSessionRepository.findCompletedStartTimesSince(any(), any(), any()))
                .thenReturn(List.of(
                        startOf(TODAY),
                        startOf(TODAY.minusDays(3)),
                        startOf(TODAY.minusDays(6)),
                        startOf(TODAY.minusDays(7)))); // outside the window

        assertThat(dashboardService.getDashboard(userId, TODAY).workout().sessionsLast7Days())
                .isEqualTo(3);
    }

    @Test
    void weight_reportsLatestAndThe30DayChange() {
        WeightLog latest = weight(TODAY, "82.00");
        when(weightLogRepository.findFirstByUserIdOrderByLoggedOnDesc(userId)).thenReturn(Optional.of(latest));
        when(weightLogRepository.findByUserIdAndLoggedOnBetweenOrderByLoggedOnAsc(
                        userId, TODAY.minusDays(30), TODAY))
                .thenReturn(List.of(weight(TODAY.minusDays(28), "85.50"), latest));

        DashboardResponse.Weight weight = dashboardService.getDashboard(userId, TODAY).weight();

        assertThat(weight.latestWeightKg()).isEqualByComparingTo("82.00");
        assertThat(weight.change30Days()).isEqualByComparingTo("-3.50");
    }

    @Test
    void weight_withOnlyOneReading_reportsNoChange() {
        WeightLog only = weight(TODAY, "82.00");
        when(weightLogRepository.findFirstByUserIdOrderByLoggedOnDesc(userId)).thenReturn(Optional.of(only));
        when(weightLogRepository.findByUserIdAndLoggedOnBetweenOrderByLoggedOnAsc(
                        userId, TODAY.minusDays(30), TODAY))
                .thenReturn(List.of(only));

        DashboardResponse.Weight weight = dashboardService.getDashboard(userId, TODAY).weight();

        assertThat(weight.latestWeightKg()).isEqualByComparingTo("82.00");
        // Comparing a reading against itself would always report 0.00, which reads as "no progress".
        assertThat(weight.change30Days()).isNull();
    }
}
