package com.groupware.document.domain;

import java.util.Objects;

public record DocumentHistory(
        DocumentEventType documentEventType,
        long businessActorEmployeeId,
        long sessionLoginHistoryId
) {
    public DocumentHistory {
        Objects.requireNonNull(documentEventType, "documentEventType");
        if (documentEventType.isApproverAction()) {
            throw new IllegalArgumentException("결재 칸에서 일어난 사건은 칸 차례와 함께 남겨야 합니다.");
        }
    }
}
