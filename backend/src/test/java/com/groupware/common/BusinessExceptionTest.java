package com.groupware.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessExceptionTest {

    @Test
    @DisplayName("상세 값을 함께 주면 예외 메시지는 'ErrorCode 이름: 상세 값'이고 ErrorCode는 그대로다.")
    void detailIsAppendedToMessage() {
        BusinessException exception = new BusinessException(ErrorCode.DOCUMENT_MANAGING_DEPARTMENT_CHANGED,
                "준비한 관리 부서 id = 7, 잠가 읽은 관리 부서 id = 8, 연도 = 2026");

        assertThat(exception.getMessage()).isEqualTo(
                "DOCUMENT_MANAGING_DEPARTMENT_CHANGED: 준비한 관리 부서 id = 7, 잠가 읽은 관리 부서 id = 8, 연도 = 2026");
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.DOCUMENT_MANAGING_DEPARTMENT_CHANGED);
    }

    @Test
    @DisplayName("상세 값 없이 만들면 예외 메시지는 ErrorCode 이름 그대로다.")
    void messageIsCodeNameWithoutDetail() {
        BusinessException exception = new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND);

        assertThat(exception.getMessage()).isEqualTo("DOCUMENT_NOT_FOUND");
    }
}
