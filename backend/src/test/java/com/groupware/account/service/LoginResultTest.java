package com.groupware.account.service;

import com.groupware.account.domain.LoginFailureType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginResultTest {

    @Test
    @DisplayName("성공 결과는 계정 ID와 로그인 이력 ID를 담고 실패 유형이 없다.")
    void successHasIdsAndNoFailureType() {
        LoginResult result = LoginResult.success(1L, 10L);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.accountId()).isEqualTo(1L);
        assertThat(result.loginHistoryId()).isEqualTo(10L);
        assertThat(result.failureType()).isNull();
    }

    @Test
    @DisplayName("실패 결과는 실패 유형만 담는다.")
    void failureHasOnlyFailureType() {
        LoginResult result = LoginResult.failure(LoginFailureType.WRONG_PASSWORD);
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.failureType()).isEqualTo(LoginFailureType.WRONG_PASSWORD);
        assertThat(result.accountId()).isNull();
        assertThat(result.loginHistoryId()).isNull();
    }

    @Test
    @DisplayName("성공 결과에 로그인 이력 ID가 없으면 만들 수 없다.")
    void rejectSuccessWithoutLoginHistoryId() {
        assertThatThrownBy(() -> LoginResult.success(1L, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("loginHistoryId");
    }

    @Test
    @DisplayName("실패 우형과 ID를 함께 담은 결과는 만들 수 없다.")
    void rejectsFailureWithIds() {
        assertThatThrownBy(() -> new LoginResult(1L, 10L, LoginFailureType.WRONG_PASSWORD))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
