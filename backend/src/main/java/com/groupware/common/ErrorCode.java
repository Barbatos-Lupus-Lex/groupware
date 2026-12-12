package com.groupware.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 올바르지 않습니다."),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "입력값을 확인해 주세요."),
    CSRF_TOKEN_INVALID(HttpStatus.FORBIDDEN,"요청을 처리할 수 없습니다. 페이지를 새로고침해 주세요."),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED,"로그인이 필요합니다."),
    DRAFTER_NOT_EMPLOYEE(HttpStatus.FORBIDDEN, "사원 계정만 문서를 작성할 수 있습니다."),
    FORM_NOT_AVAILABLE(HttpStatus.NOT_FOUND, "사용할 수 없는 양식입니다.");


    private final HttpStatus status;
    private final String message;

}
