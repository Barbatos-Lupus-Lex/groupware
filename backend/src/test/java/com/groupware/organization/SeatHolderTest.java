package com.groupware.organization;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeatHolderTest {

    @Test
    @DisplayName("문서담당은 부서장 자리의 주인으로 받지 않는다. titleOf가 문서담당에 호칭을 돌려주게 된 뒤로, 결재 자리를 막는 안전망이다.")
    void documentHandlerIsNotSeatHolder() {
        assertThatThrownBy(() -> new SeatHolder(100L, DutyType.DOCUMENT_HANDLER, 1L, false))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
