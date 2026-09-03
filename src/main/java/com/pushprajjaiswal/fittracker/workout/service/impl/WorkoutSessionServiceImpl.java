package com.pushprajjaiswal.fittracker.workout.service.impl;

import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.exercise.dto.LastSessionResponse;
import com.pushprajjaiswal.fittracker.workout.dto.SetLogResponse;
import com.pushprajjaiswal.fittracker.workout.dto.StartWorkoutSessionRequest;
import com.pushprajjaiswal.fittracker.workout.dto.UpdateSetLogRequest;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutSessionExerciseSummary;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutSessionResponse;
import com.pushprajjaiswal.fittracker.workout.entity.SetLog;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlanDay;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlanDayExercise;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutSession;
import com.pushprajjaiswal.fittracker.workout.enums.WorkoutSessionStatus;
import com.pushprajjaiswal.fittracker.workout.repository.SetLogRepository;
import com.pushprajjaiswal.fittracker.workout.repository.WorkoutPlanDayRepository;
import com.pushprajjaiswal.fittracker.workout.repository.WorkoutSessionRepository;
import com.pushprajjaiswal.fittracker.workout.service.WorkoutSessionService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Starting a session pre-materializes every set as its own {@link SetLog}
 * row, pre-filled from the user's own last completed session for that exact
 * exercise (or the plan's configured starting point if there is no history
 * yet). This is what lets logging a set be "tap the checkmark" on mobile
 * instead of typing weight and reps from scratch every time.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WorkoutSessionServiceImpl implements WorkoutSessionService {

    private static final String NO_PREVIOUS_DATA = "No previous data";

    private final WorkoutSessionRepository workoutSessionRepository;
    private final WorkoutPlanDayRepository workoutPlanDayRepository;
    private final SetLogRepository setLogRepository;

    @Override
    @Transactional
    public WorkoutSessionResponse startOrResumeSession(UUID userId, StartWorkoutSessionRequest request) {
        return workoutSessionRepository
                .findByUserIdAndStatus(userId, WorkoutSessionStatus.ACTIVE)
                .map(existing -> toResponse(loadWithSetLogs(existing.getId())))
                .orElseGet(() -> startNewSession(userId, request));
    }

    private WorkoutSessionResponse startNewSession(UUID userId, StartWorkoutSessionRequest request) {
        WorkoutPlanDay day = workoutPlanDayRepository
                .findByIdWithExercises(request.workoutPlanDayId())
                .orElseThrow(() -> new ResourceNotFoundException("Workout plan day not found."));

        WorkoutSession session = WorkoutSession.builder()
                .userId(userId)
                .workoutPlanDay(day)
                .status(WorkoutSessionStatus.ACTIVE)
                .startedAt(Instant.now())
                .build();

        for (WorkoutPlanDayExercise dayExercise : day.getExercises()) {
            seedSetLogsForExercise(session, dayExercise, userId);
        }

        WorkoutSession saved = workoutSessionRepository.save(session);
        log.info("Started workout session {} for user {} on plan day {}", saved.getId(), userId, day.getId());

        return toResponse(saved);
    }

    private void seedSetLogsForExercise(WorkoutSession session, WorkoutPlanDayExercise dayExercise, UUID userId) {
        SetLog lastSet = setLogRepository
                .findFirstByExercise_IdAndWorkoutSession_UserIdAndCompletedTrueOrderByLoggedAtDesc(
                        dayExercise.getExercise().getId(), userId)
                .orElse(null);

        BigDecimal startingWeight = lastSet != null ? lastSet.getWeight() : dayExercise.getStartWeight();
        int startingReps = lastSet != null ? lastSet.getReps() : dayExercise.getTargetReps();

        for (int setIndex = 1; setIndex <= dayExercise.getTargetSets(); setIndex++) {
            session.getSetLogs()
                    .add(SetLog.builder()
                            .workoutSession(session)
                            .exercise(dayExercise.getExercise())
                            .setIndex(setIndex)
                            .weight(startingWeight)
                            .reps(startingReps)
                            .completed(false)
                            .build());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public WorkoutSessionResponse getActiveSession(UUID userId) {
        WorkoutSession session = workoutSessionRepository
                .findByUserIdAndStatus(userId, WorkoutSessionStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("No active workout session."));

        return toResponse(loadWithSetLogs(session.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public WorkoutSessionResponse getById(UUID userId, UUID sessionId) {
        return toResponse(loadOwnedSessionWithSetLogs(userId, sessionId));
    }

    @Override
    @Transactional
    public WorkoutSessionResponse finishSession(UUID userId, UUID sessionId) {
        WorkoutSession session = loadOwnedSessionWithSetLogs(userId, sessionId);
        session.setStatus(WorkoutSessionStatus.COMPLETED);
        session.setFinishedAt(Instant.now());

        return toResponse(workoutSessionRepository.save(session));
    }

    @Override
    @Transactional
    public WorkoutSessionResponse updateSetLog(
            UUID userId, UUID sessionId, UUID setLogId, UpdateSetLogRequest request) {
        WorkoutSession session = loadOwnedSessionWithSetLogs(userId, sessionId);

        SetLog setLog = session.getSetLogs().stream()
                .filter(candidate -> candidate.getId().equals(setLogId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Set log not found in this session."));

        if (request.weight() != null) {
            setLog.setWeight(request.weight());
        }
        if (request.reps() != null) {
            setLog.setReps(request.reps());
        }
        if (request.completed() != null) {
            setLog.setCompleted(request.completed());
            setLog.setLoggedAt(request.completed() ? Instant.now() : null);
        }

        return toResponse(workoutSessionRepository.save(session));
    }

    @Override
    @Transactional(readOnly = true)
    public LastSessionResponse getLastSession(UUID userId, UUID exerciseId) {
        return setLogRepository
                .findFirstByExercise_IdAndWorkoutSession_UserIdAndCompletedTrueOrderByLoggedAtDesc(
                        exerciseId, userId)
                .map(setLog -> new LastSessionResponse(setLog.getWeight(), setLog.getReps(), setLog.getLoggedAt()))
                .orElseGet(LastSessionResponse::empty);
    }

    private WorkoutSession loadOwnedSessionWithSetLogs(UUID userId, UUID sessionId) {
        WorkoutSession session = loadWithSetLogs(sessionId);
        if (!session.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Workout session not found.");
        }
        return session;
    }

    private WorkoutSession loadWithSetLogs(UUID sessionId) {
        return workoutSessionRepository
                .findByIdWithSetLogs(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout session not found."));
    }

    private WorkoutSessionResponse toResponse(WorkoutSession session) {
        List<SetLogResponse> setLogResponses = session.getSetLogs().stream()
                .sorted(Comparator.comparing((SetLog setLog) -> setLog.getExercise().getId())
                        .thenComparing(SetLog::getSetIndex))
                .map(setLog -> new SetLogResponse(
                        setLog.getId(),
                        setLog.getExercise().getId(),
                        setLog.getSetIndex(),
                        setLog.getWeight(),
                        setLog.getReps(),
                        setLog.isCompleted()))
                .toList();

        List<WorkoutSessionExerciseSummary> exerciseSummaries = buildExerciseSummaries(session);
        String dayLabel = session.getWorkoutPlanDay() != null ? session.getWorkoutPlanDay().getLabel() : null;

        return new WorkoutSessionResponse(
                session.getId(),
                dayLabel,
                session.getStatus(),
                session.getStartedAt(),
                session.getFinishedAt(),
                exerciseSummaries,
                setLogResponses);
    }

    private List<WorkoutSessionExerciseSummary> buildExerciseSummaries(WorkoutSession session) {
        if (session.getWorkoutPlanDay() == null) {
            return List.of();
        }

        return session.getWorkoutPlanDay().getExercises().stream()
                .sorted(Comparator.comparing(WorkoutPlanDayExercise::getOrderIndex))
                .map(dayExercise -> new WorkoutSessionExerciseSummary(
                        dayExercise.getExercise().getId(),
                        dayExercise.getExercise().getName(),
                        dayExercise.getTargetSets(),
                        dayExercise.getTargetReps(),
                        buildLastSessionLabel(session.getUserId(), dayExercise.getExercise().getId(), session.getId())))
                .toList();
    }

    private String buildLastSessionLabel(UUID userId, UUID exerciseId, UUID currentSessionId) {
        return setLogRepository
                .findFirstByExercise_IdAndWorkoutSession_UserIdAndWorkoutSession_IdNotAndCompletedTrueOrderByLoggedAtDesc(
                        exerciseId, userId, currentSessionId)
                .map(setLog -> setLog.getWeight().stripTrailingZeros().toPlainString() + " kg × " + setLog.getReps())
                .orElse(NO_PREVIOUS_DATA);
    }
}
