package com.groupware.document.persistence;

import com.groupware.document.domain.ApprovalLineStep;
import com.groupware.document.domain.process.ApprovalProcess;
import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.value.ApproverSignature;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
class ApprovalLineProcessedUpdate {

    private final long documentId;
    private final int submissionRound;
    private final int step;
    private final long actualApproverEmployeeId;
    private final ApprovalProcessType approvalProcessType;
    private final LocalDateTime processedAt;
    private final String opinion;
    private final String signerName;
    private final String signerDepartmentName;
    private final String signerGradeName;
    private final String signerDutyName;

    private LocalDateTime updatedAt;
    private Long updatedBy;

    ApprovalLineProcessedUpdate(long documentId, int submissionRound, ApprovalLineStep approvedStep) {
        ApprovalProcess process = Objects.requireNonNull(approvedStep.getProcess(), "process");
        ApproverSignature signature = process.signature();
        this.documentId = documentId;
        this.submissionRound = submissionRound;
        this.step = approvedStep.getStep();
        this.actualApproverEmployeeId = process.actualApproverEmployeeId();
        this.approvalProcessType = process.processType();
        this.processedAt = process.processedAt();
        this.opinion = process.opinion();
        this.signerName = signature.name();
        this.signerDepartmentName = signature.departmentName();
        this.signerGradeName = signature.gradeName();
        this.signerDutyName = signature.dutyName();
    }
}
