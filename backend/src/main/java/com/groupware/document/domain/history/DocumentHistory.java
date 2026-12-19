package com.groupware.document.domain.history;

import java.util.Objects;

public record DocumentHistory(
        DocumentEventType documentEventType,
        long businessActorEmployeeId,
        long sessionLoginHistoryId,
        String reason
) {
    public DocumentHistory {
        Objects.requireNonNull(documentEventType, "documentEventType");
        if (documentEventType.isApproverAction()) {
            throw new IllegalArgumentException("결재 칸에서 일어난 사건은 칸 차례와 함께 남겨야 합니다.");
        }
        if (reason != null && documentEventType != DocumentEventType.WITHDRAWN) {
            throw new IllegalArgumentException("처리 이력의 사유는 회수에만 남깁니다.");
        }
        if (reason != null && reason.isBlank()) {
            throw new IllegalArgumentException("회수 사유를 남기려면 빈 글자가 아니어야 합니다.");
        }
    }

    public DocumentHistory(DocumentEventType documentEventType, long businessActorEmployeeId,
                           long sessionLoginHistoryId) {
        this(documentEventType, businessActorEmployeeId, sessionLoginHistoryId, null);
    }
}
