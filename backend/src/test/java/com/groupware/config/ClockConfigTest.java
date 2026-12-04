package com.groupware.config;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.Clock;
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

}
