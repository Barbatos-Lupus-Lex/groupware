package com.groupware.document.domain.value;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentVersionTest {

    private static final DrafterSignature SIGNATURE =
            new DrafterSignature("박대리", "영업1팀", "대리", null);

    @Test
    @DisplayName("상신 회차가 0이면 확정본으로 받지 않는다.")
    void zeroRoundIsRejected() {
        assertThatThrownBy(() -> new DocumentVersion(0, 12L, "휴가 신청합니다",
                DocumentVersion.CURRENT_RENDERER_VERSION, 7L, null, SIGNATURE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("규칙 판단에 쓴 값이 음수면 확정본으로 받지 않는다.")
    void negativeRuleConditionValueIsRejected() {
        assertThatThrownBy(() -> new DocumentVersion(1, 12L, "휴가 신청합니다",
                DocumentVersion.CURRENT_RENDERER_VERSION, 7L, new BigDecimal("-1"), SIGNATURE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("1회차이고 규칙 판단에 쓴 값이 0이면 확정본으로 받는다. 0회차와 음수를 거절하는 테스트의 경계다.")
    void firstRoundAndZeroRuleConditionValueAreAccepted() {
        assertThatCode(() -> new DocumentVersion(1, 12L, "휴가 신청합니다",
                DocumentVersion.CURRENT_RENDERER_VERSION, 7L, BigDecimal.ZERO, SIGNATURE))
                .doesNotThrowAnyException();
    }
}
