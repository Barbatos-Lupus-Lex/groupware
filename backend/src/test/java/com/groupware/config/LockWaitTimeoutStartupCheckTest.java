package com.groupware.config;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LockWaitTimeoutStartupCheckTest {

    private static final int MYSQL_DEFAULT_SECONDS = 50;

    @Test
    @DisplayName("락 대기가 3초면 통과한다.")
    void passesWhenThreeSeconds() {
        assertThatCode(() -> LockWaitTimeoutStartupCheck.verify(LockWaitTimeoutStartupCheck.EXPECTED_SECONDS))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("설정이 빠져서 MYSQL 기본값 50초면 시작을 멈춘다.")
    void failsWhenDefaultFiftySeconds() {
        assertThatThrownBy(() -> LockWaitTimeoutStartupCheck.verify(MYSQL_DEFAULT_SECONDS))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("실제 " + MYSQL_DEFAULT_SECONDS)
                .hasMessageContaining("connectionInitSqls");
    }

    @Test
    @DisplayName("값을 읽지 못해 null이면 NPE가 아니라 같은 예외로 멈춘다.")
    void failsWhenValueIsNull() {
        assertThatThrownBy(() -> LockWaitTimeoutStartupCheck.verify(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("실제 null");
    }


}
