package com.groupware.organization;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmployeeAffiliationTest {

    @Test
    @DisplayName("영업1팀 부서장의 직책 호칭은 '팀장'이다.")
    void teamHeadTitleIsTeamHead() {
        EmployeeAffiliation affiliation =
                new EmployeeAffiliation(1L, "김팀장", 10L, "영업1팀", DepartmentType.TEAM, DutyType.HEAD, "부장");

        assertThat(affiliation.dutyTitle()).isEqualTo("팀장");
    }

    @Test
    @DisplayName("보직이 없는 사원의 직책 호칭은 비어 있다.")
    void staffWithoutDutyHasNoTitle() {
        EmployeeAffiliation affiliation =
                new EmployeeAffiliation(2L, "박대리", 10L, "영업1팀", DepartmentType.TEAM, null, "대리");

        assertThat(affiliation.dutyTitle()).isNull();
    }

    @Test
    @DisplayName("문서담당의 직책 호칭은 '문서담당'이다. 결재선 계산은 보직 없음으로 보지만, 서명 복사본에는 이 호칭을 적는다(직책명-나).")
    void documentHandlerTitleIsDocumentHandler() {
        EmployeeAffiliation affiliation =
                new EmployeeAffiliation(3L, "이주임", 10L, "영업1팀", DepartmentType.TEAM, DutyType.DOCUMENT_HANDLER, "주임");

        assertThat(affiliation.dutyTitle()).isEqualTo("문서담당");
    }
}
