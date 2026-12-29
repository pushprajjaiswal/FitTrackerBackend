package com.pushprajjaiswal.fittracker.progress.repository;

import com.pushprajjaiswal.fittracker.progress.entity.WeightLog;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeightLogRepository extends JpaRepository<WeightLog, UUID> {

    Optional<WeightLog> findByUserIdAndLoggedOn(UUID userId, LocalDate loggedOn);

    /** Ascending, because the caller is almost always drawing a trend line. */
    List<WeightLog> findByUserIdAndLoggedOnBetweenOrderByLoggedOnAsc(UUID userId, LocalDate from, LocalDate to);

    Optional<WeightLog> findFirstByUserIdOrderByLoggedOnDesc(UUID userId);
}
