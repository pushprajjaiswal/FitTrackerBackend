package com.pushprajjaiswal.fittracker.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Switches on Spring's {@code @Scheduled} support. Currently backs one job -
 * {@code RefreshTokenCleanupJob} - but lives as its own opt-in, same as
 * {@code JpaAuditingConfig}, rather than as an annotation on the application
 * class, so it is obvious at a glance that this app runs background jobs at
 * all.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
