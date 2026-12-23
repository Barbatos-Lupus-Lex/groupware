package com.groupware.organization;

import java.util.Objects;

public record EmployeeName(
        long employeeId,
        String employeeName
) {

    public EmployeeName {
        Objects.requireNonNull(employeeName, "employeeName");
    }
}
