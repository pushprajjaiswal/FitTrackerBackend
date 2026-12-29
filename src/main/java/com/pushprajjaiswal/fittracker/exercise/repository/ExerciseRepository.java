package com.pushprajjaiswal.fittracker.exercise.repository;

import com.pushprajjaiswal.fittracker.exercise.entity.Exercise;
import com.pushprajjaiswal.fittracker.exercise.enums.MuscleGroup;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

public interface ExerciseRepository extends JpaRepository<Exercise, UUID> {

    /**
     * Name search plus optional muscle-group and equipment filters, all
     * independently optional. A {@code null} parameter disables that clause,
     * so one query covers every combination the catalog screen can request
     * rather than a method per permutation.
     *
     * <p>Every string parameter is wrapped in {@code CAST(... AS String)}.
     * Without it, a null argument reaches PostgreSQL as an untyped parameter
     * that the driver defaults to {@code bytea}, and the query dies with
     * {@code function lower(bytea) does not exist}. The cast tells the
     * database the column type up front, even when the value is null.
     */
    @Query("SELECT e FROM Exercise e "
            + "WHERE (CAST(:name AS String) IS NULL "
            + "       OR LOWER(e.name) LIKE LOWER(CONCAT('%', CAST(:name AS String), '%'))) "
            + "AND (:muscleGroup IS NULL OR e.muscleGroup = :muscleGroup) "
            + "AND (CAST(:equipment AS String) IS NULL "
            + "     OR LOWER(e.equipment) = LOWER(CAST(:equipment AS String)))")
    Page<Exercise> search(
            @Param("name") String name,
            @Param("muscleGroup") MuscleGroup muscleGroup,
            @Param("equipment") String equipment,
            Pageable pageable);

    boolean existsByNameIgnoreCase(String name);
}
