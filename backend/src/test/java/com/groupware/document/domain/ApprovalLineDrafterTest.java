package com.groupware.document.domain;

import com.groupware.organization.DepartmentType;
import com.groupware.organization.DutyType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApprovalLineDrafterTest {

    @Test
    @DisplayName("문서담당 기안자는 문서담당 보직을 그대로 갖지만 부서장은 아니다.")
    void documentHandlerKeepsDutyButIsNotHead() {
        ApprovalLineDrafter drafter = new ApprovalLineDrafter(1L, DutyType.DOCUMENT_HANDLER);

        assertThat(drafter.dutyType()).isEqualTo(DutyType.DOCUMENT_HANDLER);
        assertThat(drafter.isHead()).isFalse();
    }

    @Test
    @DisplayName("문서담당은 결재 자리가 아니므로 본인 결재 칸에 적을 결재 자리 호칭이 없다.")
    void documentHandlerHasNoSeatTitle() {
        ApprovalLineDrafter drafter = new ApprovalLineDrafter(1L, DutyType.DOCUMENT_HANDLER);

        assertThat(drafter.seatTitleIn(DepartmentType.TEAM)).isNull();
    }

    @Test
    @DisplayName("부서장 기안자는 부서장이고, 팀에서의 결재 자리 호칭은 '팀장'이다.")
    void headHasSeatTitle() {
        ApprovalLineDrafter drafter = new ApprovalLineDrafter(1L, DutyType.HEAD);

        assertThat(drafter.isHead()).isTrue();
        assertThat(drafter.seatTitleIn(DepartmentType.TEAM)).isEqualTo("팀장");
    }
}
