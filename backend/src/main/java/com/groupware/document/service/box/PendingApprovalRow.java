package com.groupware.document.service.box;

import java.time.LocalDateTime;

record PendingApprovalRow(
        long documentId,
        String title,
        String formName,
        boolean urgent,
        String drafterName,
        String drafterDepartmentName,
        int submissionRound,
        LocalDateTime arrivedAt,
        String originalApproverName,
        boolean unviewed
) {
}
