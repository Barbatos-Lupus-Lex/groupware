package com.groupware.document.service.box;

import com.groupware.document.domain.code.DocumentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record MyDocumentItem(
        long documentId,
        String documentNo,
        String title,
        String formName,
        DocumentStatus documentStatus,
        boolean urgent,
        Integer submissionRound,
        LocalDateTime lastSubmittedAt,
        LocalDateTime completedAt,
        LocalDateTime updatedAt,
        String currentApproverName,
        Long waitingDays,
        boolean delayed,
        boolean withdrawable
) {
    static MyDocumentItem of(MyDocumentRow row, LocalDate today) {
        if (row.currentArrivedAt() == null) {
            return new MyDocumentItem(row.documentId(), row.documentNo(), row.title(), row.formName(),
                    row.documentStatus(), row.urgent(), row.submissionRound(), row.lastSubmittedAt(),
                    row.completedAt(), row.updatedAt(), null, null, false, row.isWithdrawable());
        }
        WaitingDays waiting = WaitingDays.between(row.currentArrivedAt(), today);
        return new MyDocumentItem(row.documentId(), row.documentNo(), row.title(), row.formName(),
                row.documentStatus(), row.urgent(), row.submissionRound(), row.lastSubmittedAt(),
                row.completedAt(), row.updatedAt(), row.currentApproverName(), waiting.days(), waiting.delayed(),
                row.isWithdrawable());
    }
}
