package com.groupware.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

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
}
