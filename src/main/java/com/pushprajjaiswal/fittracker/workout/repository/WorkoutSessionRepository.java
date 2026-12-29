package com.pushprajjaiswal.fittracker.workout.repository;

import com.pushprajjaiswal.fittracker.workout.entity.WorkoutSession;
import com.pushprajjaiswal.fittracker.workout.enums.WorkoutSessionStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkoutSessionRepository extends JpaRepository<WorkoutSession, UUID> {

    Optional<WorkoutSession> findByUserIdAndStatus(UUID userId, WorkoutSessionStatus status);

    @Query("SELECT s FROM WorkoutSession s "
            + "LEFT JOIN FETCH s.setLogs sl "
            + "LEFT JOIN FETCH sl.exercise "
            + "WHERE s.id = :id")
    Optional<WorkoutSession> findByIdWithSetLogs(UUID id);

    /**
     * A page of this user's session history.
     *
     * <p>Only {@code workoutPlanDay} is fetched - a to-one association, safe
     * to join with pagination. {@code setLogs} is deliberately left alone:
     * fetch-joining a collection alongside a {@code Pageable} forces
     * Hibernate to load every matching row and paginate in memory.
     *
     * <p>{@code statuses} is a list rather than a nullable single value so
     * that "no status filter" is expressed as "all statuses". That keeps a
     * null from ever reaching the driver, which cannot infer a type for it.
     */
    @Query(
            value = "SELECT s FROM WorkoutSession s "
                    + "LEFT JOIN FETCH s.workoutPlanDay "
                    + "WHERE s.userId = :userId "
                    + "AND s.status IN :statuses "
                    + "AND s.startedAt >= :from "
                    + "AND s.startedAt < :to",
            countQuery = "SELECT COUNT(s) FROM WorkoutSession s "
                    + "WHERE s.userId = :userId "
                    + "AND s.status IN :statuses "
                    + "AND s.startedAt >= :from "
                    + "AND s.startedAt < :to")
    Page<WorkoutSession> findHistory(
            @Param("userId") UUID userId,
            @Param("statuses") Collection<WorkoutSessionStatus> statuses,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable);

    /**
     * Start instants of this user's completed sessions since a cut-off.
     * Returned as instants and bucketed into calendar days in Java rather
     * than cast to DATE in JPQL - the cast's behaviour varies by dialect,
     * and the volume here is one row per workout, not per set.
     */
    @Query("SELECT s.startedAt FROM WorkoutSession s "
            + "WHERE s.userId = :userId AND s.status = :status AND s.startedAt >= :since "
            + "ORDER BY s.startedAt DESC")
    List<Instant> findCompletedStartTimesSince(
            @Param("userId") UUID userId,
            @Param("status") WorkoutSessionStatus status,
            @Param("since") Instant since);

    /**
     * Set totals for a batch of sessions, grouped in the database. Called
     * once per page of history rather than once per session.
     */
    @Query("SELECT sl.workoutSession.id AS sessionId, "
            + "COUNT(sl) AS totalSets, "
            + "SUM(CASE WHEN sl.completed = true THEN 1L ELSE 0L END) AS completedSets, "
            + "COUNT(DISTINCT sl.exercise.id) AS exerciseCount, "
            + "COALESCE(SUM(CASE WHEN sl.completed = true THEN sl.weight * sl.reps ELSE 0 END), 0) AS totalVolume "
            + "FROM SetLog sl "
            + "WHERE sl.workoutSession.id IN :sessionIds "
            + "GROUP BY sl.workoutSession.id")
    List<SessionSetAggregate> summarizeBySessionIds(@Param("sessionIds") Collection<UUID> sessionIds);
}
