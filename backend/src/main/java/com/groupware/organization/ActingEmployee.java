package com.groupware.organization;

//직무대리 사원, 직무대리 배정 한건을 담당하는 레코드
public record ActingEmployee(
        long departmentId,
        int priority,
        long actingEmployeeId,
        boolean onLeave
) {
}
