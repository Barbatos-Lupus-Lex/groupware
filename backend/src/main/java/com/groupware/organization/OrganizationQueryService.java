package com.groupware.organization;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OrganizationQueryService {

    private final OrganizationQueryMapper organizationQueryMapper;

    public Optional<EmployeeAffiliation> findAffiliation(long employeeId, LocalDate baseDate) {
        return organizationQueryMapper.findAffiliation(employeeId, baseDate);
    }

    public List<ChainDepartment> findDepartmentChain(long departmentId, LocalDate baseDate) {
        return organizationQueryMapper.findDepartmentChain(departmentId, baseDate);
    }

    public Optional<String> findDepartmentName(long departmentId, LocalDate baseDate) {
        return organizationQueryMapper.findDepartmentName(departmentId, baseDate);
    }

    public List<SeatHolder> findSeatHolders(List<Long> departmentIds, LocalDate baseDate) {
        if (departmentIds.isEmpty()) {
            return List.of();
        }
        return organizationQueryMapper.findSeatHolders(departmentIds, baseDate);
    }

    public List<ActingEmployee> findActingEmployees(List<Long> departmentIds, LocalDateTime baseTime, LocalDate baseDate) {
        if (departmentIds.isEmpty()) {
            return List.of();
        }
        return organizationQueryMapper.findActingEmployees(departmentIds, baseTime, baseDate);
    }

    public List<Long> findProxyEmployeeIds(long originalApproverEmployeeId, LocalDateTime baseTime) {
        return organizationQueryMapper.findProxyEmployeeIds(originalApproverEmployeeId, baseTime);
    }

    public List<EmployeeName> findEmployeeNames(List<Long> employeeIds) {
        if (employeeIds.isEmpty()) {
            return List.of();
        }
        return organizationQueryMapper.findEmployeeNames(employeeIds);
    }



}
