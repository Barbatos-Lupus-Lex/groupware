package com.groupware.document.persistence;

import com.groupware.document.domain.code.ApprovalLineStatus;
import com.groupware.document.domain.ApprovalLineStep;
import com.groupware.document.domain.code.ApproverType;
import com.groupware.organization.DepartmentType;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
class ApprovalLineInsert {

    private final long documentId;
    private final int submissionRound;
    private final int step;
    private final String stepDepartmentName;
    private final DepartmentType stepDepartmentType;
    private final String stepDutyName;
    private final ApprovalLineStatus approvalLineStatus;
    private final long originalApproverEmployeeId;
    private final long approverEmployeeId;
    private final ApproverType approverType;
    private final LocalDateTime arrivedAt;

    private LocalDateTime createdAt;
    private Long createdBy;
    private LocalDateTime updatedAt;
    private Long updatedBy;

    ApprovalLineInsert(DocumentVersionInsert documentVersion, ApprovalLineStep approvalLineStep) {
        this.documentId = documentVersion.getDocumentId();
        this.submissionRound = documentVersion.getSubmissionRound();
        this.step = approvalLineStep.getStep();
        this.stepDepartmentName = approvalLineStep.getStepDepartmentName();
        this.stepDepartmentType = approvalLineStep.getStepDepartmentType();
        this.stepDutyName = approvalLineStep.getStepDutyName();
        this.approvalLineStatus = approvalLineStep.getStatus();
        this.originalApproverEmployeeId = approvalLineStep.getOriginalApproverEmployeeId();
        this.approverEmployeeId = approvalLineStep.getApproverEmployeeId();
        this.approverType = approvalLineStep.getApproverType();
        this.arrivedAt = approvalLineStep.getArrivedAt();
    }
}
