package com.groupware.web;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler globalExceptionHandler = new GlobalExceptionHandler();

    @Test
    @DisplayName("락 대기 초과와 교착은 409와 TRY_AGAIN_LATER, '잠시 후 다시 시도해 주세요.'로 응답한다.")
    void lockFailuresReturnTryAgainLater() {
        ProblemDetail lockWaitTimeout = globalExceptionHandler.handleLockFailure(
                new CannotAcquireLockException("락 대기 초과"));
        ProblemDetail deadlock = globalExceptionHandler.handleLockFailure(
                new PessimisticLockingFailureException("교착"));

        assertThat(lockWaitTimeout.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(lockWaitTimeout.getProperties()).containsEntry("code", "TRY_AGAIN_LATER");
        assertThat(lockWaitTimeout.getDetail()).isEqualTo("잠시 후 다시 시도해 주세요.");
        assertThat(deadlock.getProperties()).containsEntry("code", "TRY_AGAIN_LATER");
    }

    @Test
    @DisplayName("처리하지 않은 예외는 500과 INTERNAL_ERROR, 일반 문구로 응답하고 예외 메시지는 응답에 넣지 않는다.")
    void unexpectedExceptionReturnsInternalError() {
        ResponseEntity<ProblemDetail> response = globalExceptionHandler.handleUnexpectedException(
                new IllegalStateException("채번 레코드가 없습니다: 부서 id 7, 연도 2026"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getProperties()).containsEntry("code", "INTERNAL_ERROR");
        assertThat(response.getBody().getDetail())
                .isEqualTo("요청을 처리하지 못했습니다. 문제가 계속되면 관리자에게 문의해 주세요.");
    }

    @Test
    @DisplayName("Spring 표준 오류 예외는 500으로 바꾸지 않고 그 예외의 상태와 헤더를 그대로 돌려준다.")
    void springErrorResponseKeepsItsStatus() {
        ResponseEntity<ProblemDetail> response = globalExceptionHandler.handleUnexpectedException(
                new HttpRequestMethodNotSupportedException("GET", List.of("POST")));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getHeaders().getAllow()).containsExactly(HttpMethod.POST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED.value());
    }

    @Test
    @DisplayName("상세 값을 담은 업무 예외도 응답에는 고정 문구와 code만 싣고 상세 값은 싣지 않는다.")
    void businessExceptionDetailIsNotInResponse() {
        ProblemDetail problemDetail = globalExceptionHandler.handleBusinessException(
                new BusinessException(ErrorCode.DOCUMENT_MANAGING_DEPARTMENT_CHANGED,
                        "준비한 관리 부서 id = 7, 잠가 읽은 관리 부서 id = 8, 연도 = 2026"));

        assertThat(problemDetail.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problemDetail.getProperties()).containsEntry("code", "DOCUMENT_MANAGING_DEPARTMENT_CHANGED");
        assertThat(problemDetail.getDetail())
                .isEqualTo(ErrorCode.DOCUMENT_MANAGING_DEPARTMENT_CHANGED.getMessage());
    }
}
