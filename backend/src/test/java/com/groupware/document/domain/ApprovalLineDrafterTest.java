package com.groupware.document.domain;

import com.groupware.organization.DutyType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApprovalLineDrafterTest {

    @Test
    @DisplayName("문서담당은 결재선 계산의 기안자 보직으로 받지 않는다. titleOf가 문서담당에 호칭을 돌려주게 된 뒤로, 결재 자리를 막는 안전망이다.")
    void documentHandlerIsNotDrafterDuty() {
        assertThatThrownBy(() -> new ApprovalLineDrafter(1L, DutyType.DOCUMENT_HANDLER))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
