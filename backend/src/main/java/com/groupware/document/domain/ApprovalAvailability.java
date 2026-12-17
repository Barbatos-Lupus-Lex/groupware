package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;

public enum ApprovalAvailability {
    SELF,
    SELF_WITH_PROXY_OVERLAP,
    PROXY,
    PROXY_OVERLAPPED,
    NONE;

    ApprovalProcessType toProcessType() {
        return switch (this) {
            case SELF, SELF_WITH_PROXY_OVERLAP -> ApprovalProcessType.SELF;
            case PROXY -> ApprovalProcessType.PROXY;
            case PROXY_OVERLAPPED -> throw new BusinessException(ErrorCode.PROXY_ASSIGNMENT_OVERLAPPED);
            case NONE -> throw new BusinessException(ErrorCode.NOT_APPROVAL_TURN);
        };
    }
}
