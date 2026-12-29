package com.pushprajjaiswal.fittracker.dashboard.service.impl;

import com.pushprajjaiswal.fittracker.dashboard.dto.DashboardResponse;
import com.pushprajjaiswal.fittracker.dashboard.service.DashboardService;
import com.pushprajjaiswal.fittracker.hydration.repository.WaterLogRepository;
import com.pushprajjaiswal.fittracker.nutrition.repository.DailyNutritionTotals;
import com.pushprajjaiswal.fittracker.nutrition.repository.MealRepository;
import com.pushprajjaiswal.fittracker.progress.entity.WeightLog;
import com.pushprajjaiswal.fittracker.progress.repository.WeightLogRepository;
import com.pushprajjaiswal.fittracker.user.entity.User;
import com.pushprajjaiswal.fittracker.user.repository.UserRepository;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlan;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlanDay;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutSession;
import com.pushprajjaiswal.fittracker.workout.enums.WorkoutSessionStatus;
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
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A read-only aggregator over the other modules. It reads their repositories
 * directly rather than going through their services, because what it needs -
 * a day's macro totals, a streak - are aggregate reads that no single module
 * owns as behaviour. The dependency runs one way only (dashboard depends on
 * nutrition, workout, progress, hydration and user; none of them knows this
 * class exists), so the module graph stays a DAG.
 *
 * <p>Nothing here writes. In particular it must not create the day's meal
 * rows the way {@code MealService.getMealsForDate} does - opening a home
 * screen should not manufacture data.
 */
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    /** How far back to look for consecutive workout days before giving up. */
    private static final int STREAK_LOOKBACK_DAYS = 365;

    private static final int WEIGHT_COMPARISON_DAYS = 30;

    private final MealRepository mealRepository;
    private final WorkoutPlanRepository workoutPlanRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final WeightLogRepository weightLogRepository;
    private final WaterLogRepository waterLogRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(UUID userId, LocalDate date) {
        LocalDate day = date != null ? date : LocalDate.now(clock);

        return new DashboardResponse(
                day,
                buildNutrition(userId, day),
                buildWorkout(userId, day),
                buildWeight(userId),
                buildWater(userId, day));
    }

    private DashboardResponse.Nutrition buildNutrition(UUID userId, LocalDate day) {
        DailyNutritionTotals totals = mealRepository.sumMacrosForDate(userId, day);
        return new DashboardResponse.Nutrition(
                totals.getKcal(), totals.getProtein(), totals.getCarbs(), totals.getFat(), totals.getItemCount());
    }

    private DashboardResponse.Workout buildWorkout(UUID userId, LocalDate day) {
        DayOfWeek dayOfWeek = day.getDayOfWeek();

        Optional<WorkoutPlanDay> planDay = workoutPlanRepository
                .findByUserIdAndActiveTrue(userId)
                .map(WorkoutPlan::getDays)
                .orElseGet(List::of)
                .stream()
                .filter(candidate -> candidate.getDayOfWeek() == dayOfWeek)
                .findFirst();

        UUID activeSessionId = workoutSessionRepository
                .findByUserIdAndStatus(userId, WorkoutSessionStatus.ACTIVE)
                .map(WorkoutSession::getId)
                .orElse(null);

        Set<LocalDate> completedDays = completedWorkoutDays(userId);

        return new DashboardResponse.Workout(
                dayOfWeek,
                planDay.map(WorkoutPlanDay::getLabel).orElse(null),
                planDay.map(WorkoutPlanDay::isRestDay).orElse(false),
                activeSessionId,
                completedDays.contains(day),
                completedDays.stream()
                        .filter(d -> !d.isBefore(day.minusDays(6)) && !d.isAfter(day))
                        .count(),
                streakEndingOn(completedDays, day));
    }

    private Set<LocalDate> completedWorkoutDays(UUID userId) {
        Instant since = LocalDate.now(clock)
                .minusDays(STREAK_LOOKBACK_DAYS)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();

        return workoutSessionRepository
                .findCompletedStartTimesSince(userId, WorkoutSessionStatus.COMPLETED, since)
                .stream()
                .map(instant -> instant.atZone(ZoneOffset.UTC).toLocalDate())
                .collect(Collectors.toSet());
    }

    /**
     * Consecutive days ending on {@code day}, or on the day before it. Today
     * not being logged yet must not read as "streak broken" - it is only
     * broken once a whole day has passed with nothing completed.
     */
    private int streakEndingOn(Set<LocalDate> completedDays, LocalDate day) {
        LocalDate cursor = completedDays.contains(day) ? day : day.minusDays(1);

        int streak = 0;
        while (completedDays.contains(cursor) && streak < STREAK_LOOKBACK_DAYS) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private DashboardResponse.Water buildWater(UUID userId, LocalDate day) {
        long totalMl = waterLogRepository.sumForDate(userId, day);
        int goalMl = userRepository
                .findById(userId)
                .map(User::getDailyWaterGoalMl)
                .orElse(0);
        int progressPercent = goalMl > 0 ? (int) Math.min(100, totalMl * 100 / goalMl) : 0;

        return new DashboardResponse.Water(totalMl, goalMl, progressPercent, goalMl > 0 && totalMl >= goalMl);
    }

    private DashboardResponse.Weight buildWeight(UUID userId) {
        WeightLog latest =
                weightLogRepository.findFirstByUserIdOrderByLoggedOnDesc(userId).orElse(null);
        if (latest == null) {
            return new DashboardResponse.Weight(null, null, null);
        }

        // Earliest reading in the window before the latest one, so the delta
        // spans real readings rather than assuming a value on the boundary.
        BigDecimal change = weightLogRepository
                .findByUserIdAndLoggedOnBetweenOrderByLoggedOnAsc(
                        userId, latest.getLoggedOn().minusDays(WEIGHT_COMPARISON_DAYS), latest.getLoggedOn())
                .stream()
                .findFirst()
                .filter(earliest -> !earliest.getId().equals(latest.getId()))
                .map(earliest -> latest.getWeightKg().subtract(earliest.getWeightKg()))
                .orElse(null);

        return new DashboardResponse.Weight(latest.getWeightKg(), latest.getLoggedOn(), change);
    }
}
