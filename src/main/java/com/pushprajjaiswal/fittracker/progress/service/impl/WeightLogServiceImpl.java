package com.pushprajjaiswal.fittracker.progress.service.impl;

import com.pushprajjaiswal.fittracker.common.exception.BadRequestException;
import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.progress.dto.LogWeightRequest;
import com.pushprajjaiswal.fittracker.progress.dto.WeightLogResponse;
import com.pushprajjaiswal.fittracker.progress.dto.WeightTrendResponse;
import com.pushprajjaiswal.fittracker.progress.entity.WeightLog;
import com.pushprajjaiswal.fittracker.progress.mapper.WeightLogMapper;
import com.pushprajjaiswal.fittracker.progress.repository.WeightLogRepository;
import com.pushprajjaiswal.fittracker.progress.service.WeightLogService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Body-weight tracking. Logging is an upsert keyed on (user, day), matching
 * the database's own uniqueness rule, so a client that retries a request -
 * or a user who weighs in twice before breakfast - never produces two points
 * on the same day of the trend.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WeightLogServiceImpl implements WeightLogService {

    private static final int DEFAULT_WINDOW_DAYS = 90;

    private final WeightLogRepository weightLogRepository;
    private final WeightLogMapper weightLogMapper;
    private final Clock clock;

    @Override
    @Transactional
    public WeightLogResponse logWeight(UUID userId, LogWeightRequest request) {
        rejectFutureDate(request.loggedOn());

        WeightLog weightLog = weightLogRepository
                .findByUserIdAndLoggedOn(userId, request.loggedOn())
                .orElseGet(() -> WeightLog.builder()
                        .userId(userId)
                        .loggedOn(request.loggedOn())
                        .build());

        weightLog.setWeightKg(request.weightKg());
        weightLog.setNote(request.note());

        WeightLog saved = weightLogRepository.save(weightLog);
        log.info("Logged weight for user {} on {}", userId, saved.getLoggedOn());

        return weightLogMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WeightLogResponse> getRange(UUID userId, LocalDate from, LocalDate to) {
        return findInWindow(userId, from, to).stream()
                .map(weightLogMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WeightTrendResponse getTrend(UUID userId, LocalDate from, LocalDate to) {
        List<WeightLog> entries = findInWindow(userId, from, to);
        if (entries.isEmpty()) {
            return WeightTrendResponse.empty();
        }

        // findInWindow returns ascending, so first and last are the extremes of the window.
        WeightLog earliest = entries.get(0);
        WeightLog latest = entries.get(entries.size() - 1);

        BigDecimal min = entries.stream()
                .map(WeightLog::getWeightKg)
                .min(Comparator.naturalOrder())
                .orElseThrow();
        BigDecimal max = entries.stream()
                .map(WeightLog::getWeightKg)
                .max(Comparator.naturalOrder())
                .orElseThrow();

        return new WeightTrendResponse(
                latest.getWeightKg(),
                latest.getLoggedOn(),
                earliest.getWeightKg(),
                earliest.getLoggedOn(),
                latest.getWeightKg().subtract(earliest.getWeightKg()),
                min,
                max,
                entries.size());
    }

    @Override
    @Transactional
    public void delete(UUID userId, UUID weightLogId) {
        WeightLog weightLog = weightLogRepository
                .findById(weightLogId)
                .filter(candidate -> candidate.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Weight log not found."));

        weightLogRepository.delete(weightLog);
    }

    private List<WeightLog> findInWindow(UUID userId, LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(clock);
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_WINDOW_DAYS);

        if (start.isAfter(end)) {
            throw new BadRequestException("'from' must not be after 'to'.");
        }
        return weightLogRepository.findByUserIdAndLoggedOnBetweenOrderByLoggedOnAsc(userId, start, end);
    }

    /**
     * The server clock is UTC but the user may be a day ahead of it, so
     * "tomorrow" is tolerated and only genuinely future dates are refused.
     * Without the tolerance, anyone east of UTC would be unable to log a
     * weigh-in on their own morning.
     */
    private void rejectFutureDate(LocalDate loggedOn) {
        if (loggedOn.isAfter(LocalDate.now(clock).plusDays(1))) {
            throw new BadRequestException("Cannot log a weight for a future date.");
        }
    }
}
