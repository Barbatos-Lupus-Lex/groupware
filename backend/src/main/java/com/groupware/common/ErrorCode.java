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
    FORM_NOT_AVAILABLE(HttpStatus.NOT_FOUND, "사용할 수 없는 양식입니다."),
    APPROVAL_RULE_UNAVAILABLE(HttpStatus.CONFLICT, "이 양식의 전결 규칙을 정할 수 없어 상신할 수 없습니다. 관리자에게 문의해 주세요."),
    APPROVAL_LINE_UNAVAILABLE(HttpStatus.CONFLICT, "결재선을 정할 수 없어 상신할 수 없습니다. 관리자에게 문의해 주세요."),
    DOCUMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "문서를 찾을 수 없습니다."),
    DOCUMENT_NOT_DRAFT(HttpStatus.CONFLICT, "이미 상신된 문서는 고칠 수 없습니다."),
    DOCUMENT_NOT_REJECTED(HttpStatus.CONFLICT, "반려된 문서만 다시 올릴 수 있습니다."),
    DOCUMENT_VERSION_CONFLICT(HttpStatus.CONFLICT, "다른 곳에서 먼저 바뀌었습니다. 문서를 다시 불러와 주세요."),
    FORM_NOT_SUBMITTABLE(HttpStatus.CONFLICT, "사용하지 않는 양식이라 상신할 수 없습니다. 관리자에게 문의해 주세요."),
    DOCUMENT_NOT_IN_PROGRESS(HttpStatus.CONFLICT, "결재 중인 문서가 아닙니다."),
    DOCUMENT_RESUBMITTED(HttpStatus.CONFLICT, "문서가 다시 상신되었습니다. 새 내용을 불러와 주세요."),
    NOT_APPROVAL_TURN(HttpStatus.CONFLICT, "지금 결재할 차례가 아닙니다."),
    APPROVAL_ALREADY_STARTED(HttpStatus.CONFLICT, "이미 승인한 결재자가 있어 회수할 수 없습니다."),
    PROXY_ASSIGNMENT_OVERLAPPED(HttpStatus.CONFLICT, "대결 배정이 겹쳐 처리할 수 없습니다. 관리자에게 문의해 주세요."),
    APPROVER_NOT_EMPLOYEE(HttpStatus.FORBIDDEN, "사원 계정만 결재할 수 있습니다."),
    APPROVER_NOT_AFFILIATED(HttpStatus.CONFLICT, "소속 정보를 찾을 수 없어 결재할 수 없습니다. 관리자에게 문의해 주세요."),
    DOCUMENT_MANAGING_DEPARTMENT_CHANGED(HttpStatus.CONFLICT, "이 문서를 맡은 부서가 방금 바뀌었습니다. 다시 승인하면 바뀐 부서의 문서 번호로 완료됩니다."),
    TRY_AGAIN_LATER(HttpStatus.CONFLICT, "잠시 후 다시 시도해 주세요."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "요청을 처리하지 못했습니다. 문제가 계속되면 관리자에게 문의해 주세요.");

    private final HttpStatus status;
    private final String message;

}
