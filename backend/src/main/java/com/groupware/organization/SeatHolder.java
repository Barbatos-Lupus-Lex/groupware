package com.groupware.organization;

import java.util.Objects;

public record SeatHolder(
        long departmentId,
        DutyType dutyType,
        long employeeId,
        boolean onLeave
) {
    public SeatHolder {
        Objects.requireNonNull(dutyType, "dutyType");
        if (dutyType == DutyType.DOCUMENT_HANDLER) {
            throw new IllegalArgumentException("문서담당은 부서장 자리가 아닙니다.");
        }
    }
}
