package com.groupware.document.service;

import com.groupware.document.domain.ApprovalLineStatus;
import com.groupware.document.domain.ApprovalProcessType;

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
