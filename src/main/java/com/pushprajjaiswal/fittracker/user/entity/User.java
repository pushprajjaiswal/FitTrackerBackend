package com.pushprajjaiswal.fittracker.user.entity;

import com.pushprajjaiswal.fittracker.common.audit.Auditable;
import com.pushprajjaiswal.fittracker.user.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * {@code organization_id} is intentionally present and unused today. The
 * platform is single-tenant, so it is always {@code null}. When multi-tenant
 * gym support ships, the migration is: create {@code organizations}, backfill
 * this column, make it {@code NOT NULL}, add the foreign key - additive, not
 * a redesign.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false, of = "id")
public class User extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 50)
    private Role role;

    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    /**
     * Per-user hydration target. Lives here until the platform grows a real
     * preferences table; see the comment on the column in V11.
     */
    @Column(name = "daily_water_goal_ml", nullable = false)
    @Builder.Default
    private int dailyWaterGoalMl = 3000;
}
