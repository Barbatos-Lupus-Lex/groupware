package com.groupware.organization;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Mapper
interface OrganizationQueryMapper {

    Optional<EmployeeAffiliation> findAffiliation(
            @Param("employeeId") long employeeId,
            @Param("baseDate") LocalDate baseDate
    );

    List<ChainDepartment> findDepartmentChain(
            @Param("departmentId") long departmentId,
            @Param("baseDate") LocalDate baseDate
    );

    Optional<String> findDepartmentName(
            @Param("departmentId") long departmentId,
            @Param("baseDate") LocalDate baseDate
    );

    List<SeatHolder> findSeatHolders(
            @Param("departmentIds") List<Long> departmentIds,
            @Param("baseDate") LocalDate baseDate
    );

    List<ActingEmployee> findActingEmployees(
            @Param("departmentIds") List<Long> departmentIds,
            @Param("baseTime") LocalDateTime baseTime,
            @Param("baseDate") LocalDate baseDate
    );


    List<Long> findProxyEmployeeIds(
            @Param("originalApproverEmployeeId") long originalApproverEmployeeId,
            @Param("baseTime") LocalDateTime baseTime
    );

    List<EmployeeName> findEmployeeNames(@Param("employeeIds") List<Long> employeeIds);
}
