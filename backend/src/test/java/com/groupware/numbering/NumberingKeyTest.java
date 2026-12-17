package com.groupware.numbering;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NumberingKeyTest {

    @Test
    @DisplayName("기간은 네 자리 연도이거나, 기간으로 나누지 않는 번호를 위한 0이다.")
    void periodIsYearOrZero() {
        assertThatCode(() -> new NumberingKey(NumberingType.DOCUMENT_REGISTRATION, 10L, 2026))
                .doesNotThrowAnyException();
        assertThatCode(() -> new NumberingKey(NumberingType.DOCUMENT_REGISTRATION, 10L, 0))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("단위가 음수이거나 기간이 네 자리 연도가 아니면 만들 수 없다.")
    void rejectsInvalidScopeAndPeriod() {
        assertThatThrownBy(() -> new NumberingKey(NumberingType.DOCUMENT_REGISTRATION, -1L, 2026))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NumberingKey(NumberingType.DOCUMENT_REGISTRATION, 10L, 999))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
