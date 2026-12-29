package com.pushprajjaiswal.fittracker.hydration.service.impl;

import com.pushprajjaiswal.fittracker.common.exception.BadRequestException;
import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.hydration.dto.AddWaterRequest;
import com.pushprajjaiswal.fittracker.hydration.dto.DailyWaterResponse;
import com.pushprajjaiswal.fittracker.hydration.dto.UpdateWaterGoalRequest;
import com.pushprajjaiswal.fittracker.hydration.dto.WaterHistoryEntry;
import com.pushprajjaiswal.fittracker.hydration.dto.WaterLogResponse;
import com.pushprajjaiswal.fittracker.hydration.entity.WaterLog;
import com.pushprajjaiswal.fittracker.hydration.repository.DailyWaterTotal;
import com.pushprajjaiswal.fittracker.hydration.repository.WaterLogRepository;
import com.pushprajjaiswal.fittracker.hydration.service.WaterLogService;
import com.pushprajjaiswal.fittracker.user.entity.User;
import com.pushprajjaiswal.fittracker.user.repository.UserRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hydration tracking. Every mutating call returns the whole recalculated day
 * rather than just the row it touched, so the client's progress ring is
 * always consistent with the server after a single request - no follow-up
 * GET, and no drift if two taps race.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WaterLogServiceImpl implements WaterLogService {

    private static final int MAX_HISTORY_DAYS = 366;

    private final WaterLogRepository waterLogRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    @Override
    @Transactional
    public DailyWaterResponse addWater(UUID userId, AddWaterRequest request) {
        LocalDate day = request.loggedOn() != null ? request.loggedOn() : LocalDate.now(clock);
        rejectFutureDate(day);

        waterLogRepository.save(WaterLog.builder()
                .userId(userId)
                .loggedOn(day)
                .amountMl(request.amountMl())
                .build());

        log.info("Logged {} ml of water for user {} on {}", request.amountMl(), userId, day);
        return buildDay(userId, day);
    }

    @Override
    @Transactional(readOnly = true)
    public DailyWaterResponse getDay(UUID userId, LocalDate date) {
        return buildDay(userId, date != null ? date : LocalDate.now(clock));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WaterHistoryEntry> getHistory(UUID userId, LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(clock);
        LocalDate start = from != null ? from : end.minusDays(29);

        if (start.isAfter(end)) {
            throw new BadRequestException("'from' must not be after 'to'.");
        }
        if (start.plusDays(MAX_HISTORY_DAYS).isBefore(end)) {
            throw new BadRequestException("Range must not exceed " + MAX_HISTORY_DAYS + " days.");
        }

        Map<LocalDate, DailyWaterTotal> byDay = waterLogRepository.sumByDayBetween(userId, start, end).stream()
                .collect(Collectors.toMap(DailyWaterTotal::getLoggedOn, Function.identity()));

        int goalMl = loadUser(userId).getDailyWaterGoalMl();

        // The query returns only days that have entries. A chart needs a bar
        // for every day in the window, so the gaps are filled here as zeros.
        List<WaterHistoryEntry> history = new ArrayList<>();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            DailyWaterTotal total = byDay.get(day);
            long totalMl = total != null ? total.getTotalMl() : 0L;
            history.add(new WaterHistoryEntry(
                    day, totalMl, total != null ? total.getEntryCount() : 0L, totalMl >= goalMl));
        }
        return history;
    }

    @Override
    @Transactional
    public DailyWaterResponse removeEntry(UUID userId, UUID waterLogId) {
        WaterLog entry = waterLogRepository
                .findById(waterLogId)
                .filter(candidate -> candidate.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Water log not found."));

        LocalDate day = entry.getLoggedOn();
        waterLogRepository.delete(entry);
        waterLogRepository.flush();

        return buildDay(userId, day);
    }

    @Override
    @Transactional
    public DailyWaterResponse updateGoal(UUID userId, UpdateWaterGoalRequest request) {
        User user = loadUser(userId);
        user.setDailyWaterGoalMl(request.dailyGoalMl());
        userRepository.save(user);

        return buildDay(userId, LocalDate.now(clock));
    }

    private DailyWaterResponse buildDay(UUID userId, LocalDate day) {
        long totalMl = waterLogRepository.sumForDate(userId, day);
        int goalMl = loadUser(userId).getDailyWaterGoalMl();

        List<WaterLogResponse> entries =
                waterLogRepository.findByUserIdAndLoggedOnOrderByCreatedAtDesc(userId, day).stream()
                        .map(entry -> new WaterLogResponse(entry.getId(), entry.getAmountMl(), entry.getCreatedAt()))
                        .toList();

        // Capped so a progress ring cannot render past full; totalMl is uncapped.
        int progressPercent = goalMl > 0 ? (int) Math.min(100, totalMl * 100 / goalMl) : 0;

        return new DailyWaterResponse(day, totalMl, goalMl, progressPercent, totalMl >= goalMl, entries);
    }

    private User loadUser(UUID userId) {
        return userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    /** Same one-day tolerance as weight logging, for users ahead of UTC. */
    private void rejectFutureDate(LocalDate day) {
        if (day.isAfter(LocalDate.now(clock).plusDays(1))) {
            throw new BadRequestException("Cannot log water for a future date.");
        }
    }
}
