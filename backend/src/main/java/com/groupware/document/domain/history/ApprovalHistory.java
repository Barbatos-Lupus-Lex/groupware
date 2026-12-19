package com.groupware.document.domain.history;

import java.util.Objects;

public record ApprovalHistory(
        DocumentEventType documentEventType,
        int step,
        long businessActorEmployeeId,
        long sessionLoginHistoryId
) {
    public ApprovalHistory {
        Objects.requireNonNull(documentEventType, "documentEventType");
        if (!documentEventType.isApproverAction()) {
            throw new IllegalArgumentException("결재 칸에서 일어난 사건만 칸 차례와 함께 남깁니다.");
        }
        if (step < 1) {
            throw new IllegalArgumentException("결재 칸의 차례는 1부터 시작합니다.");
        }
    }
}
