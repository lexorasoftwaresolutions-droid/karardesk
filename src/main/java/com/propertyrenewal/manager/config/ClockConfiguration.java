package com.propertyrenewal.manager.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;
import java.time.ZoneId;

/** One application clock (in the business time zone) so "today" is consistent and testable. */
@Configuration
@EnableScheduling
public class ClockConfiguration {

    @Bean
    public Clock applicationClock(ApplicationProperties properties) {
        return Clock.system(ZoneId.of(properties.reminders().timeZone()));
    }
}
