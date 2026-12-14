package com.groupware.document.service;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.ApprovalCandidate;
import com.groupware.document.domain.ApprovalLineDepartment;
import com.groupware.document.domain.ApprovalLineDepartments;
import com.groupware.document.domain.ApprovalLineDrafter;
import com.groupware.organization.ActingEmployee;
import com.groupware.organization.ChainDepartment;
import com.groupware.organization.DutyType;
import com.groupware.organization.EmployeeAffiliation;
import com.groupware.organization.SeatHolder;

import java.util.Comparator;
import java.util.List;

// 조직 조회 결과를 결재선 계산기(document.domain)가 읽는 모양으로 옮겨 담는다.
// 도메인이 조직 조회 레코드의 모양을 모르게 하려고, 옮겨 담는 일은 서비스 계층에서 한다(조립위치-가).
final class ApprovalLineAssembler {

    private ApprovalLineAssembler() {
    }

    static ApprovalLineDrafter drafterOf(EmployeeAffiliation affiliation) {
        // 문서담당은 결재 자리가 아니므로, 결재선 계산에서는 보직이 없는 사원과 같게 본다
        DutyType dutyType = affiliation.dutyType() == DutyType.DOCUMENT_HANDLER ? null : affiliation.dutyType();
        return new ApprovalLineDrafter(affiliation.employeeId(), dutyType);
    }

    static ApprovalLineDepartments departmentsOf(List<ChainDepartment> chain,
                                                 List<SeatHolder> seatHolders,
                                                 List<ActingEmployee> actingEmployees) {
        // 조회 쿼리의 ORDER BY에 기대지 않고, 기안자 부서(depth 0)부터 위로 직접 줄 세운다
        List<ApprovalLineDepartment> departments = chain.stream()
                .sorted(Comparator.comparingInt(department -> department.depth()))
                .map(department -> lineDepartmentOf(department, seatHolders, actingEmployees))
                .toList();
        return new ApprovalLineDepartments(departments);
    }

    private static ApprovalLineDepartment lineDepartmentOf(ChainDepartment department,
                                                           List<SeatHolder> seatHolders,
                                                           List<ActingEmployee> actingEmployees) {
        long departmentId = department.departmentId();
        return new ApprovalLineDepartment(
                department.departmentName(),
                department.departmentType(),
                seatHolderOf(seatHolders, departmentId, DutyType.HEAD),
                seatHolderOf(seatHolders, departmentId, DutyType.DEPUTY_HEAD),
                actingCandidatesOf(actingEmployees, departmentId));
    }

    // 한 부서의 한 자리(부서장 또는 부부서장)를 맡은 사람을 후보로 옮긴다. 없으면 null이다
    private static ApprovalCandidate seatHolderOf(List<SeatHolder> seatHolders, long departmentId, DutyType dutyType) {
        List<SeatHolder> holders = seatHolders.stream()
                .filter(holder -> holder.departmentId() == departmentId && holder.dutyType() == dutyType)
                .toList();
        // 규칙은 한 자리에 한 명이다. 기간이 겹치게 잘못 들어간 데이터로 둘 이상이 조회되면,
        // 누가 그 자리를 맡는지 정할 수 없어 상신을 멈춘다(겹침-가)
        if (holders.size() > 1) {
            throw new BusinessException(ErrorCode.APPROVAL_LINE_UNAVAILABLE);
        }
        if (holders.isEmpty()) {
            return null;
        }

        // 위에서 한 명뿐임을 확인했으므로, 처음 것이 곧 그 자리를 맡은 사람이다
        SeatHolder holder = holders.getFirst();
        return new ApprovalCandidate(holder.employeeId(), holder.onLeave());
    }

    // 한 부서의 직무대리를 순위 순서로 후보로 옮긴다. 조회 쿼리의 ORDER BY에 기대지 않는다
    private static List<ApprovalCandidate> actingCandidatesOf(List<ActingEmployee> actingEmployees, long departmentId) {
        return actingEmployees.stream()
                .filter(acting -> acting.departmentId() == departmentId)
                .sorted(Comparator.comparingInt(acting -> acting.priority()))
                .map(acting -> new ApprovalCandidate(acting.actingEmployeeId(), acting.onLeave()))
                .toList();
    }
}
