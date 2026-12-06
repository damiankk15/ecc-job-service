package com.ecc.job.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides the {@link Clock} "today" is read from, so the rules that depend on the date can be tested with a fixed clock.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
@Configuration
public class ClockConfig {

    /**
     * Creates the system clock in the default time zone.
     *
     * @return the clock
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
