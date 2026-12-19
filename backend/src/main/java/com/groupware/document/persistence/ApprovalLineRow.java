package com.groupware.document.persistence;

import com.groupware.document.domain.code.ApprovalLineStatus;
import com.groupware.document.domain.code.ApproverType;
import com.groupware.organization.DepartmentType;

import java.time.LocalDateTime;

record ApprovalLineRow(
        int step,
        String stepDepartmentName,
        DepartmentType stepDepartmentType,
        String stepDutyName,
        ApprovalLineStatus approvalLineStatus,
        long originalApproverEmployeeId,
        long approverEmployeeId,
        ApproverType approverType,
        LocalDateTime arrivedAt,
        Long actualApproverEmployeeId
) {
}
