package com.pushprajjaiswal.fittracker.hydration.repository;

import com.pushprajjaiswal.fittracker.hydration.entity.WaterLog;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WaterLogRepository extends JpaRepository<WaterLog, UUID> {

    /** Newest first, so the client can offer "undo that last glass". */
    List<WaterLog> findByUserIdAndLoggedOnOrderByCreatedAtDesc(UUID userId, LocalDate loggedOn);

    /**
     * Daily totals across a range, one row per day that has any entries.
     * Days with nothing logged are absent rather than zero - the caller
     * fills gaps, because only it knows which days it wants to show.
     */
    @Query("SELECT w.loggedOn AS loggedOn, SUM(w.amountMl) AS totalMl, COUNT(w) AS entryCount "
            + "FROM WaterLog w "
            + "WHERE w.userId = :userId AND w.loggedOn BETWEEN :from AND :to "
            + "GROUP BY w.loggedOn "
            + "ORDER BY w.loggedOn ASC")
    List<DailyWaterTotal> sumByDayBetween(
            @Param("userId") UUID userId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT COALESCE(SUM(w.amountMl), 0) FROM WaterLog w "
            + "WHERE w.userId = :userId AND w.loggedOn = :date")
    long sumForDate(@Param("userId") UUID userId, @Param("date") LocalDate date);
}
