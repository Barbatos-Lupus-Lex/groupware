package com.groupware.organization;

import java.util.Objects;

public record ChainDepartment(
        long departmentId,
        String departmentName,
        DepartmentType departmentType,
        int depth
) {

    public ChainDepartment {
        Objects.requireNonNull(departmentName, "departmentName");
        Objects.requireNonNull(departmentType, "departmentType");
    }

}
