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
    }

    public boolean isHead() {
        return dutyType == DutyType.HEAD;
    }

    boolean isSameEmployee(Long otherEmployeeId) {
        return employeeId.equals(otherEmployeeId);
    }

    String seatTitleIn(DepartmentType departmentType) {
        if (dutyType == null || !dutyType.isSeat()) {
            return null;
        }
        return departmentType.titleOf(dutyType);
    }
}
