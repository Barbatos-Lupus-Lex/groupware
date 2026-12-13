package com.groupware.document.domain;

import com.groupware.organization.DepartmentType;
import com.groupware.organization.DutyType;

import java.util.Objects;

public record ApprovalLineDrafter(
        Long employeeId,
        DutyType dutyType
) {
    public ApprovalLineDrafter {
        Objects.requireNonNull(employeeId, "employeeId");
        if (dutyType == DutyType.DOCUMENT_HANDLER) {
            throw new IllegalArgumentException("문서담당은 결재선 계산의 기안자 직책으로 쓰지 않습니다.");
        }
    }

    public boolean isHead() {
        return dutyType == DutyType.HEAD;
    }

    boolean isSameEmployee(Long otherEmployeeId) {
        return employeeId.equals(otherEmployeeId);
    }

    String dutyTitleIn(DepartmentType departmentType) {
        if (dutyType == null) {
            return null;
        }
        return departmentType.titleOf(dutyType);
    }
}
