package com.groupware.document.service.view;

import com.groupware.document.domain.code.ApprovalLineStatus;
import com.groupware.document.domain.code.ApprovalProcessType;

import java.time.LocalDateTime;

record DocumentViewApprovalLine(
        int submissionRound,
        int step,
        String stepDepartmentName,
        String stepDutyName,
        ApprovalLineStatus approvalLineStatus,
        String approverName,
        ApprovalProcessType approvalProcessType,
        String signerName,
        String signerDepartmentName,
        String signerGradeName,
        String signerDutyName,
        LocalDateTime processedAt,
        String opinion
) {
}
