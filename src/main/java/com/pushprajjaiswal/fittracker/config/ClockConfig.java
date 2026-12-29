package com.pushprajjaiswal.fittracker.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Injecting a {@link Clock} rather than calling {@code LocalDate.now()}
 * directly means "today" can be pinned in tests. Without it, any test
 * involving a date boundary either sleeps, or silently changes behaviour
 * depending on when it runs.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
