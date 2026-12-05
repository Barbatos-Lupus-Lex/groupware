package com.groupware.config;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(ClockConfig.class)
class ClockConfigTest {

    private final Clock clock;

    @Autowired
    ClockConfigTest(Clock clock) {
        this.clock = clock;
    }

    @Test
    @DisplayName("Clock Bean의 시간대는 Asia/Seoul이다.")
    void clockUseSeoulZone() {
        assertThat(clock.getZone()).isEqualTo(ZoneId.of("Asia/Seoul"));
    }

    @Test
    @DisplayName("마이크로초 아래 자릿수는 반올림하지 않고 버린다")
    void truncatesBelowMicroseconds() {
        Clock base = Clock.fixed(Instant.parse("2026-12-04T01:00:00.123456789Z"), ZoneId.of("Asia/Seoul"));

        Instant actual = ClockConfig.truncateToMicros(base).instant();

        assertThat(actual).isEqualTo(Instant.parse("2026-12-04T01:00:00.123456Z"));
    }

}
