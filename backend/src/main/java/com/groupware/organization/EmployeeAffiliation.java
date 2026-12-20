package com.groupware.organization;

import java.util.Objects;

//사원 한 명의 기준일 소속 정보(소속 부서, 직책, 직급)전체
public record EmployeeAffiliation(
        long employeeId,
        String employeeName,
        long departmentId,
        String departmentName,
        DepartmentType departmentType,
        DutyType dutyType,
        String gradeName
) {

    public EmployeeAffiliation {
        Objects.requireNonNull(employeeName, "employeeName");
        Objects.requireNonNull(departmentName, "departmentName");
        Objects.requireNonNull(departmentType, "departmentType");
        Objects.requireNonNull(gradeName, "gradeName");
    }

    public String dutyTitle() {
        if (dutyType == null) {
            return null;
        }
        return departmentType.titleOf(dutyType);
    }

}
