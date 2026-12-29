package com.pushprajjaiswal.fittracker.workout.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pushprajjaiswal.fittracker.common.exception.ResourceNotFoundException;
import com.pushprajjaiswal.fittracker.common.exception.WorkoutSessionNotActiveException;
import com.pushprajjaiswal.fittracker.exercise.dto.LastSessionResponse;
import com.pushprajjaiswal.fittracker.exercise.entity.Exercise;
import com.pushprajjaiswal.fittracker.exercise.enums.MuscleGroup;
import com.pushprajjaiswal.fittracker.workout.dto.StartWorkoutSessionRequest;
import com.pushprajjaiswal.fittracker.workout.dto.UpdateSetLogRequest;
import com.pushprajjaiswal.fittracker.common.response.PageResponse;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutSessionResponse;
import com.pushprajjaiswal.fittracker.workout.dto.WorkoutSessionSummaryResponse;
import com.pushprajjaiswal.fittracker.workout.entity.SetLog;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlanDay;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutPlanDayExercise;
import com.pushprajjaiswal.fittracker.workout.entity.WorkoutSession;
import com.pushprajjaiswal.fittracker.workout.enums.WorkoutSessionStatus;
import com.pushprajjaiswal.fittracker.workout.repository.SessionSetAggregate;
import com.pushprajjaiswal.fittracker.workout.repository.SetLogRepository;
import com.pushprajjaiswal.fittracker.workout.repository.WorkoutPlanDayRepository;
import com.pushprajjaiswal.fittracker.workout.repository.WorkoutSessionRepository;
import com.pushprajjaiswal.fittracker.workout.service.impl.WorkoutSessionServiceImpl;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class WorkoutSessionServiceImplTest {

    @Mock
    private WorkoutSessionRepository workoutSessionRepository;

    @Mock
    private WorkoutPlanDayRepository workoutPlanDayRepository;

    @Mock
    private SetLogRepository setLogRepository;

    private WorkoutSessionServiceImpl workoutSessionService;

    private final UUID userId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        workoutSessionService =
                new WorkoutSessionServiceImpl(workoutSessionRepository, workoutPlanDayRepository, setLogRepository);
    }

    private Exercise buildExercise() {
        return Exercise.builder()
                .id(exerciseId)
                .name("Bench press")
                .muscleGroup(MuscleGroup.CHEST)
                .build();
    }

    private WorkoutPlanDay buildDayWithOneExercise(int targetSets, int targetReps, BigDecimal startWeight) {
        WorkoutPlanDay day = WorkoutPlanDay.builder()
                .id(UUID.randomUUID())
                .label("Push A")
                .restDay(false)
                .build();

        WorkoutPlanDayExercise dayExercise = WorkoutPlanDayExercise.builder()
                .id(UUID.randomUUID())
                .workoutPlanDay(day)
                .exercise(buildExercise())
                .orderIndex(0)
                .targetSets(targetSets)
                .targetReps(targetReps)
                .startWeight(startWeight)
                .build();

        day.getExercises().add(dayExercise);
        return day;
    }

    @Test
    void startOrResumeSession_withNoHistory_seedsSetLogsFromPlanDefaults() {
        WorkoutPlanDay day = buildDayWithOneExercise(3, 8, new BigDecimal("40.00"));
        StartWorkoutSessionRequest request = new StartWorkoutSessionRequest(day.getId());

        when(workoutSessionRepository.findByUserIdAndStatus(userId, WorkoutSessionStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(workoutPlanDayRepository.findByIdWithExercises(day.getId())).thenReturn(Optional.of(day));
        when(setLogRepository.findFirstByExercise_IdAndWorkoutSession_UserIdAndCompletedTrueOrderByLoggedAtDesc(
                        exerciseId, userId))
                .thenReturn(Optional.empty());
        when(setLogRepository
                        .findFirstByExercise_IdAndWorkoutSession_UserIdAndWorkoutSession_IdNotAndCompletedTrueOrderByLoggedAtDesc(
                                any(), any(), any()))
                .thenReturn(Optional.empty());
        when(workoutSessionRepository.save(any(WorkoutSession.class))).thenAnswer(invocation -> {
            WorkoutSession session = invocation.getArgument(0);
            session.setId(UUID.randomUUID());
            return session;
        });

        WorkoutSessionResponse response = workoutSessionService.startOrResumeSession(userId, request);

        assertThat(response.setLogs()).hasSize(3);
        assertThat(response.setLogs()).allSatisfy(setLog -> {
            assertThat(setLog.weight()).isEqualByComparingTo("40.00");
            assertThat(setLog.reps()).isEqualTo(8);
            assertThat(setLog.completed()).isFalse();
        });
        assertThat(response.exercises()).hasSize(1);
        assertThat(response.exercises().get(0).lastSessionLabel()).isEqualTo("No previous data");
    }

    @Test
    void startOrResumeSession_withPriorCompletedSet_seedsFromLastSessionInstead() {
        WorkoutPlanDay day = buildDayWithOneExercise(1, 8, new BigDecimal("40.00"));
        StartWorkoutSessionRequest request = new StartWorkoutSessionRequest(day.getId());

        SetLog previousSet = SetLog.builder()
                .weight(new BigDecimal("42.50"))
                .reps(10)
                .completed(true)
                .loggedAt(Instant.now())
                .build();

        when(workoutSessionRepository.findByUserIdAndStatus(userId, WorkoutSessionStatus.ACTIVE))
                .thenReturn(Optional.empty());
        when(workoutPlanDayRepository.findByIdWithExercises(day.getId())).thenReturn(Optional.of(day));
        when(setLogRepository.findFirstByExercise_IdAndWorkoutSession_UserIdAndCompletedTrueOrderByLoggedAtDesc(
                        exerciseId, userId))
                .thenReturn(Optional.of(previousSet));
        when(setLogRepository
                        .findFirstByExercise_IdAndWorkoutSession_UserIdAndWorkoutSession_IdNotAndCompletedTrueOrderByLoggedAtDesc(
                                any(), any(), any()))
                .thenReturn(Optional.of(previousSet));
        when(workoutSessionRepository.save(any(WorkoutSession.class))).thenAnswer(invocation -> {
            WorkoutSession session = invocation.getArgument(0);
            session.setId(UUID.randomUUID());
            return session;
        });

        WorkoutSessionResponse response = workoutSessionService.startOrResumeSession(userId, request);

        assertThat(response.setLogs()).hasSize(1);
        assertThat(response.setLogs().get(0).weight()).isEqualByComparingTo("42.50");
        assertThat(response.setLogs().get(0).reps()).isEqualTo(10);
        assertThat(response.exercises().get(0).lastSessionLabel()).isEqualTo("42.5 kg × 10");
    }

    @Test
    void startOrResumeSession_withExistingActiveSession_returnsItInsteadOfCreatingNew() {
        WorkoutSession existing = WorkoutSession.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .status(WorkoutSessionStatus.ACTIVE)
                .startedAt(Instant.now())
                .build();

        when(workoutSessionRepository.findByUserIdAndStatus(userId, WorkoutSessionStatus.ACTIVE))
                .thenReturn(Optional.of(existing));
        when(workoutSessionRepository.findByIdWithSetLogs(existing.getId())).thenReturn(Optional.of(existing));

        WorkoutSessionResponse response = workoutSessionService.startOrResumeSession(
                userId, new StartWorkoutSessionRequest(UUID.randomUUID()));

        assertThat(response.id()).isEqualTo(existing.getId());
        verify(workoutPlanDayRepository, never()).findByIdWithExercises(any());
        verify(workoutSessionRepository, never()).save(any());
    }

    @Test
    void updateSetLog_markingCompleted_setsLoggedAt() {
        WorkoutSession session = WorkoutSession.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .status(WorkoutSessionStatus.ACTIVE)
                .startedAt(Instant.now())
                .build();
        SetLog setLog = SetLog.builder()
                .id(UUID.randomUUID())
                .exercise(buildExercise())
                .setIndex(1)
                .weight(new BigDecimal("40.00"))
                .reps(8)
                .completed(false)
                .build();
        session.getSetLogs().add(setLog);

        when(workoutSessionRepository.findByIdWithSetLogs(session.getId())).thenReturn(Optional.of(session));
        when(workoutSessionRepository.save(any(WorkoutSession.class))).thenReturn(session);

        WorkoutSessionResponse response = workoutSessionService.updateSetLog(
                userId, session.getId(), setLog.getId(), new UpdateSetLogRequest(null, null, true));

        assertThat(response.setLogs().get(0).completed()).isTrue();
        assertThat(setLog.getLoggedAt()).isNotNull();
    }

    @Test
    void updateSetLog_forSessionOwnedByAnotherUser_throwsResourceNotFoundException() {
        WorkoutSession session = WorkoutSession.builder()
                .id(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .status(WorkoutSessionStatus.ACTIVE)
                .startedAt(Instant.now())
                .build();

        when(workoutSessionRepository.findByIdWithSetLogs(session.getId())).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> workoutSessionService.updateSetLog(
                        userId, session.getId(), UUID.randomUUID(), new UpdateSetLogRequest(null, null, true)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void finishSession_setsStatusAndFinishedAt() {
        WorkoutSession session = WorkoutSession.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .status(WorkoutSessionStatus.ACTIVE)
                .startedAt(Instant.now())
                .build();

        when(workoutSessionRepository.findByIdWithSetLogs(session.getId())).thenReturn(Optional.of(session));
        when(workoutSessionRepository.save(any(WorkoutSession.class))).thenReturn(session);

        WorkoutSessionResponse response = workoutSessionService.finishSession(userId, session.getId());

        assertThat(response.status()).isEqualTo(WorkoutSessionStatus.COMPLETED);
        assertThat(session.getFinishedAt()).isNotNull();
    }

    @Test
    void cancelSession_setsStatusToAbandonedAndFinishedAt() {
        WorkoutSession session = WorkoutSession.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .status(WorkoutSessionStatus.ACTIVE)
                .startedAt(Instant.now())
                .build();

        when(workoutSessionRepository.findByIdWithSetLogs(session.getId())).thenReturn(Optional.of(session));
        when(workoutSessionRepository.save(any(WorkoutSession.class))).thenReturn(session);

        WorkoutSessionResponse response = workoutSessionService.cancelSession(userId, session.getId());

        assertThat(response.status()).isEqualTo(WorkoutSessionStatus.ABANDONED);
        assertThat(session.getFinishedAt()).isNotNull();
    }

    @Test
    void cancelSession_forAnAlreadyCompletedSession_throwsAndLeavesItUnchanged() {
        Instant originalFinishedAt = Instant.now().minusSeconds(3600);
        WorkoutSession session = WorkoutSession.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .status(WorkoutSessionStatus.COMPLETED)
                .startedAt(Instant.now().minusSeconds(7200))
                .finishedAt(originalFinishedAt)
                .build();

        when(workoutSessionRepository.findByIdWithSetLogs(session.getId())).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> workoutSessionService.cancelSession(userId, session.getId()))
                .isInstanceOf(WorkoutSessionNotActiveException.class);

        // A completed session must stay COMPLETED - cancel is not a way to
        // retroactively turn a finished workout into an abandoned one.
        assertThat(session.getStatus()).isEqualTo(WorkoutSessionStatus.COMPLETED);
        assertThat(session.getFinishedAt()).isEqualTo(originalFinishedAt);
        verify(workoutSessionRepository, never()).save(any());
    }

    @Test
    void cancelSession_forSessionOwnedByAnotherUser_throwsResourceNotFoundException() {
        WorkoutSession session = WorkoutSession.builder()
                .id(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .status(WorkoutSessionStatus.ACTIVE)
                .startedAt(Instant.now())
                .build();

        when(workoutSessionRepository.findByIdWithSetLogs(session.getId())).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> workoutSessionService.cancelSession(userId, session.getId()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void finishSession_forAnAlreadyCompletedSession_throwsAndDoesNotOverwriteFinishedAt() {
        Instant originalFinishedAt = Instant.now().minusSeconds(3600);
        WorkoutSession session = WorkoutSession.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .status(WorkoutSessionStatus.COMPLETED)
                .startedAt(Instant.now().minusSeconds(7200))
                .finishedAt(originalFinishedAt)
                .build();

        when(workoutSessionRepository.findByIdWithSetLogs(session.getId())).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> workoutSessionService.finishSession(userId, session.getId()))
                .isInstanceOf(WorkoutSessionNotActiveException.class);

        assertThat(session.getFinishedAt()).isEqualTo(originalFinishedAt);
        verify(workoutSessionRepository, never()).save(any());
    }

    @Test
    void finishSession_forAnAbandonedSession_throws() {
        WorkoutSession session = WorkoutSession.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .status(WorkoutSessionStatus.ABANDONED)
                .startedAt(Instant.now())
                .build();

        when(workoutSessionRepository.findByIdWithSetLogs(session.getId())).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> workoutSessionService.finishSession(userId, session.getId()))
                .isInstanceOf(WorkoutSessionNotActiveException.class);
    }

    @Test
    void updateSetLog_forACompletedSession_throwsAndLeavesTheSetLogUnchanged() {
        WorkoutSession session = WorkoutSession.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .status(WorkoutSessionStatus.COMPLETED)
                .startedAt(Instant.now().minusSeconds(3600))
                .finishedAt(Instant.now())
                .build();
        SetLog setLog = SetLog.builder()
                .id(UUID.randomUUID())
                .exercise(buildExercise())
                .setIndex(1)
                .weight(new BigDecimal("40.00"))
                .reps(8)
                .completed(true)
                .build();
        session.getSetLogs().add(setLog);

        when(workoutSessionRepository.findByIdWithSetLogs(session.getId())).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> workoutSessionService.updateSetLog(
                        userId, session.getId(), setLog.getId(), new UpdateSetLogRequest(new BigDecimal("99"), 99, false)))
                .isInstanceOf(WorkoutSessionNotActiveException.class);

        // The set log this attack would have rewritten - and that future
        // sessions read back as "last time" - must be untouched.
        assertThat(setLog.getWeight()).isEqualByComparingTo("40.00");
        assertThat(setLog.getReps()).isEqualTo(8);
        assertThat(setLog.isCompleted()).isTrue();
        verify(workoutSessionRepository, never()).save(any());
    }

    @Test
    void getLastSession_withNoHistory_returnsEmptyResponse() {
        when(setLogRepository.findFirstByExercise_IdAndWorkoutSession_UserIdAndCompletedTrueOrderByLoggedAtDesc(
                        exerciseId, userId))
                .thenReturn(Optional.empty());

        LastSessionResponse response = workoutSessionService.getLastSession(userId, exerciseId);

        assertThat(response.weight()).isNull();
        assertThat(response.reps()).isNull();
    }

    /** Minimal stand-in for the interface projection the repository returns. */
    private SessionSetAggregate aggregate(
            UUID sessionId, long totalSets, long completedSets, long exerciseCount, String volume) {
        return new SessionSetAggregate() {
            @Override
            public UUID getSessionId() {
                return sessionId;
            }

            @Override
            public long getTotalSets() {
                return totalSets;
            }

            @Override
            public long getCompletedSets() {
                return completedSets;
            }

            @Override
            public long getExerciseCount() {
                return exerciseCount;
            }

            @Override
            public BigDecimal getTotalVolume() {
                return new BigDecimal(volume);
            }
        };
    }

    @Test
    void getHistory_withNoStatusFilter_queriesEveryStatus() {
        Pageable pageable = PageRequest.of(0, 20);
        when(workoutSessionRepository.findHistory(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.<WorkoutSession>of()));

        workoutSessionService.getHistory(userId, null, null, null, pageable);

        verify(workoutSessionRepository)
                .findHistory(
                        eq(userId),
                        argThat(statuses -> statuses.containsAll(List.of(WorkoutSessionStatus.values()))),
                        eq(Instant.EPOCH),
                        any(Instant.class),
                        eq(pageable));
    }

    @Test
    void getHistory_withDateRange_usesAnExclusiveUpperBound() {
        Pageable pageable = PageRequest.of(0, 20);
        when(workoutSessionRepository.findHistory(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.<WorkoutSession>of()));

        workoutSessionService.getHistory(
                userId, WorkoutSessionStatus.COMPLETED, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 12), pageable);

        // `to` is inclusive to the caller, so the query bound is the start of the following day.
        verify(workoutSessionRepository)
                .findHistory(
                        eq(userId),
                        eq(List.of(WorkoutSessionStatus.COMPLETED)),
                        eq(Instant.parse("2026-01-10T00:00:00Z")),
                        eq(Instant.parse("2026-01-13T00:00:00Z")),
                        eq(pageable));
    }

    @Test
    void getHistory_mergesSetTotalsAndComputesDuration() {
        UUID sessionId = UUID.randomUUID();
        Instant startedAt = Instant.parse("2026-01-10T10:00:00Z");
        WorkoutSession session = WorkoutSession.builder()
                .id(sessionId)
                .userId(userId)
                .status(WorkoutSessionStatus.COMPLETED)
                .startedAt(startedAt)
                .finishedAt(startedAt.plusSeconds(3600))
                .build();
        Pageable pageable = PageRequest.of(0, 20);

        when(workoutSessionRepository.findHistory(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(session), pageable, 1));
        when(workoutSessionRepository.summarizeBySessionIds(List.of(sessionId)))
                .thenReturn(List.of(aggregate(sessionId, 12L, 10L, 4L, "5400.00")));

        PageResponse<WorkoutSessionSummaryResponse> result =
                workoutSessionService.getHistory(userId, null, null, null, pageable);

        WorkoutSessionSummaryResponse summary = result.items().get(0);
        assertThat(summary.durationSeconds()).isEqualTo(3600L);
        assertThat(summary.totalSets()).isEqualTo(12L);
        assertThat(summary.completedSets()).isEqualTo(10L);
        assertThat(summary.exerciseCount()).isEqualTo(4L);
        assertThat(summary.totalVolume()).isEqualByComparingTo("5400.00");
    }

    @Test
    void getHistory_forSessionWithNoSetLogs_reportsZerosNotNulls() {
        UUID sessionId = UUID.randomUUID();
        WorkoutSession session = WorkoutSession.builder()
                .id(sessionId)
                .userId(userId)
                .status(WorkoutSessionStatus.ACTIVE)
                .startedAt(Instant.parse("2026-01-10T10:00:00Z"))
                .build();
        Pageable pageable = PageRequest.of(0, 20);

        when(workoutSessionRepository.findHistory(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(session), pageable, 1));
        when(workoutSessionRepository.summarizeBySessionIds(List.of(sessionId)))
                .thenReturn(List.of());

        WorkoutSessionSummaryResponse summary = workoutSessionService
                .getHistory(userId, null, null, null, pageable)
                .items()
                .get(0);

        assertThat(summary.durationSeconds()).isNull();
        assertThat(summary.totalSets()).isZero();
        assertThat(summary.totalVolume()).isEqualByComparingTo("0");
    }

    @Test
    void getHistory_withEmptyPage_skipsTheAggregateQuery() {
        Pageable pageable = PageRequest.of(0, 20);
        when(workoutSessionRepository.findHistory(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.<WorkoutSession>of()));

        workoutSessionService.getHistory(userId, null, null, null, pageable);

        verify(workoutSessionRepository, never()).summarizeBySessionIds(any());
    }
}
