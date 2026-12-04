package com.groupware.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return truncateToMicros(Clock.system(ZoneId.of("Asia/Seoul")));
    }

    static Clock truncateToMicros(Clock base) {
        return Clock.tick(base, Duration.of(1, ChronoUnit.MICROS));
    }
}
