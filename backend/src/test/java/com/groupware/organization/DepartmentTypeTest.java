package com.groupware.organization;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class DepartmentTypeTest {

    @ParameterizedTest
    @EnumSource(DepartmentType.class)
    @DisplayName("문서담당의 호칭은 부서 유형과 상관없이 '문서담당'이다(직책명-나).")
    void documentHandlerTitleIsSameForEveryDepartmentType(DepartmentType departmentType) {
        assertThat(departmentType.titleOf(DutyType.DOCUMENT_HANDLER)).isEqualTo("문서담당");
    }
}
