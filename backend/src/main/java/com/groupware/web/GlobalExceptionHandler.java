package com.groupware.web;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.security.core.AuthenticationException;

@Slf4j @RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ProblemDetail handleBusinessException(BusinessException businessException) {
        ErrorCode errorCode = businessException.getErrorCode();
        log.info("업무 예외: {}", businessException.getMessage());
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(errorCode.getStatus(), errorCode.getMessage());
        problemDetail.setProperty("code",errorCode.name());
        return problemDetail;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationException(MethodArgumentNotValidException exception) {
        ErrorCode errorCode = ErrorCode.INVALID_REQUEST;
        log.info("입력값 검증 실패 : code = {}", errorCode.name());
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(errorCode.getStatus(), errorCode.getMessage());
        problemDetail.setProperty("code", errorCode.name());
        return problemDetail;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableBody(HttpMessageNotReadableException exception) {
        ErrorCode errorCode = ErrorCode.INVALID_REQUEST;
        log.info("요청 본문 읽기 실패: code = {}", errorCode.name());
        return toProblemDetail(errorCode);
    }

    @ExceptionHandler(CsrfException.class)
    public ProblemDetail handleCsrfException(CsrfException csrfException) {
        ErrorCode errorCode = ErrorCode.CSRF_TOKEN_INVALID;
        log.warn("CSRF 검증 실패: code = {}", errorCode.name());
        return toProblemDetail(errorCode);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDeniedException(AccessDeniedException exception) {
        ErrorCode errorCode = ErrorCode.ACCESS_DENIED;
        log.warn("접근 거부: code = {}", errorCode.name());
        return toProblemDetail(errorCode);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthenticationException(AuthenticationException exception) {
        ErrorCode errorCode = ErrorCode.UNAUTHORIZED;
        log.warn("인증 필요: code = {}", errorCode.name());
        return toProblemDetail(errorCode);
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ProblemDetail handleLockFailure(PessimisticLockingFailureException exception) {
        ErrorCode errorCode = ErrorCode.TRY_AGAIN_LATER;
        log.warn("락 대기 초과 또는 교착: code = {}, exception = {}", errorCode.name(),
                exception.getClass().getSimpleName(), exception);
        return toProblemDetail(errorCode);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpectedException(Exception exception) {
        if (exception instanceof ErrorResponse errorResponse) {
            log.info("Spring 표준 오류: status = {}, exception = {}", errorResponse.getStatusCode().value(),
                    exception.getClass().getSimpleName());
            return ResponseEntity.status(errorResponse.getStatusCode())
                    .headers(errorResponse.getHeaders())
                    .body(errorResponse.getBody());
        }
        ErrorCode errorCode = ErrorCode.INTERNAL_ERROR;
        log.error("처리하지 않은 예외: code = {}", errorCode.name(), exception);
        return ResponseEntity.status(errorCode.getStatus()).body(toProblemDetail(errorCode));
    }


    private ProblemDetail toProblemDetail(ErrorCode errorCode) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(errorCode.getStatus(), errorCode.getMessage());
        problemDetail.setProperty("code", errorCode.name());
        return problemDetail;
    }

}
