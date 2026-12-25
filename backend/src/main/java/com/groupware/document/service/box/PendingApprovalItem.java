package com.groupware.document.service.box;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record PendingApprovalItem(
        long documentId,
        String title,
        String formName,
        boolean urgent,
        String drafterName,
        String drafterDepartmentName,
        int submissionRound,
        LocalDateTime arrivedAt,
        long waitingDays,
        boolean delayed,
        String originalApproverName,
        boolean unviewed
) {
    static PendingApprovalItem of(PendingApprovalRow row, LocalDate today) {
        WaitingDays waiting = WaitingDays.between(row.arrivedAt(), today);
        return new PendingApprovalItem(row.documentId(), row.title(), row.formName(), row.urgent(),
                row.drafterName(), row.drafterDepartmentName(), row.submissionRound(), row.arrivedAt(),
                waiting.days(), waiting.delayed(), row.originalApproverName(), row.unviewed());
    }
}
