package com.groupware.document.service;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.ApprovalLineDepartments;
import com.groupware.document.domain.ApprovalLineDrafter;
import com.groupware.document.domain.ApprovalStep;
import com.groupware.organization.ActingEmployee;
import com.groupware.organization.ChainDepartment;
import com.groupware.organization.DepartmentType;
import com.groupware.organization.DutyType;
import com.groupware.organization.EmployeeAffiliation;
import com.groupware.organization.SeatHolder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApprovalLineAssemblerTest {

    private static final long DRAFTER = 1L;
    private static final long TEAM_HEAD = 10L;
    private static final long FIRST_ACTING = 11L;
    private static final long DEPUTY = 12L;
    private static final long NEXT_TEAM_HEAD = 13L;
    private static final long SECOND_ACTING = 14L;
    private static final long NEXT_DEPUTY = 15L;
    private static final long OFFICE_HEAD = 20L;

    private static final long SALES_TEAM = 100L;
    private static final long SALES_OFFICE = 200L;

    private static final ApprovalLineDrafter STAFF = new ApprovalLineDrafter(DRAFTER, null);

    @Test
    @DisplayName("보직이 없는 기안자는 보직 없음으로 옮겨 담는다.")
    void staffDrafterHasNoDuty() {
        ApprovalLineDrafter drafter = ApprovalLineAssembler.drafterOf(affiliationWith(null));

        assertThat(drafter).isEqualTo(new ApprovalLineDrafter(DRAFTER, null));
    }

    @Test
    @DisplayName("문서담당인 기안자는 결재 자리가 아니므로 보직 없음으로 옮겨 담는다.")
    void documentHandlerDrafterIsTreatedAsStaff() {
        ApprovalLineDrafter drafter = ApprovalLineAssembler.drafterOf(affiliationWith(DutyType.DOCUMENT_HANDLER));

        assertThat(drafter).isEqualTo(new ApprovalLineDrafter(DRAFTER, null));
    }

    @Test
    @DisplayName("부서장인 기안자는 부서장 보직을 그대로 옮겨 담는다.")
    void headDrafterKeepsHeadDuty() {
        ApprovalLineDrafter drafter = ApprovalLineAssembler.drafterOf(affiliationWith(DutyType.HEAD));

        assertThat(drafter).isEqualTo(new ApprovalLineDrafter(DRAFTER, DutyType.HEAD));
    }

    @Test
    @DisplayName("부서 체인이 depth 순서로 오지 않아도 기안자 부서부터 위로 차례대로, 부서마다 그 부서의 부서장이 결재하도록 담는다.")
    void ordersDepartmentsFromDrafterUpward() {
        ApprovalLineDepartments departments = ApprovalLineAssembler.departmentsOf(
                List.of(salesOffice(), salesTeam()),
                List.of(head(SALES_TEAM, TEAM_HEAD, false), deputy(SALES_TEAM, DEPUTY), head(SALES_OFFICE, OFFICE_HEAD, false)),
                List.of());

        List<ApprovalStep> steps = departments.createApprovalLine(STAFF, DepartmentType.OFFICE).steps();

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "영업1팀", "팀장", TEAM_HEAD, TEAM_HEAD),
                new ApprovalStep(2, "영업실", "실장", OFFICE_HEAD, OFFICE_HEAD));
    }

    @Test
    @DisplayName("부서장이 휴직이면 직무대리를 순위 순서로 담아 1순위가 결재하고, 원결재자는 부서장으로 남는다.")
    void actingCandidatesAreOrderedByPriority() {
        ApprovalLineDepartments departments = ApprovalLineAssembler.departmentsOf(
                List.of(salesTeam()),
                List.of(head(SALES_TEAM, TEAM_HEAD, true)),
                List.of(acting(SALES_TEAM, 2, SECOND_ACTING), acting(SALES_TEAM, 1, FIRST_ACTING)));

        List<ApprovalStep> steps = departments.createApprovalLine(STAFF, DepartmentType.TEAM).steps();

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "영업1팀", "팀장", TEAM_HEAD, FIRST_ACTING));
    }

    @Test
    @DisplayName("부서장 행이 없고 부부서장만 있으면 부부서장이 그 부서 자리를 맡도록 담는다.")
    void deputyTakesSeatWhenNoHead() {
        ApprovalLineDepartments departments = ApprovalLineAssembler.departmentsOf(
                List.of(salesTeam()),
                List.of(deputy(SALES_TEAM, DEPUTY)),
                List.of());

        List<ApprovalStep> steps = departments.createApprovalLine(STAFF, DepartmentType.TEAM).steps();

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "영업1팀", "팀장", DEPUTY, DEPUTY));
    }

    @Test
    @DisplayName("상신하는 날짜에 한 부서의 부서장이 둘로 조회되면 상신 요청을 APPROVAL_LINE_UNAVAILABLE로 거절한다.")
    void rejectsTwoHeadsInOneDepartment() {
        List<SeatHolder> overlappingHeads = List.of(head(SALES_TEAM, TEAM_HEAD, false), head(SALES_TEAM, NEXT_TEAM_HEAD, false));

        assertThatThrownBy(() -> ApprovalLineAssembler.departmentsOf(List.of(salesTeam()), overlappingHeads, List.of()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.APPROVAL_LINE_UNAVAILABLE);
    }

    @Test
    @DisplayName("상신하는 날짜에 한 부서의 부부서장이 둘로 조회되면 상신 요청을 APPROVAL_LINE_UNAVAILABLE로 거절한다.")
    void rejectsTwoDeputiesInOneDepartment() {
        List<SeatHolder> overlappingDeputies = List.of(deputy(SALES_TEAM, DEPUTY), deputy(SALES_TEAM, NEXT_DEPUTY));

        assertThatThrownBy(() -> ApprovalLineAssembler.departmentsOf(List.of(salesTeam()), overlappingDeputies, List.of()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.APPROVAL_LINE_UNAVAILABLE);
    }

    private static EmployeeAffiliation affiliationWith(DutyType dutyType) {
        return new EmployeeAffiliation(DRAFTER, "김사원", SALES_TEAM, "영업1팀", DepartmentType.TEAM, dutyType, "사원");
    }

    private static ChainDepartment salesTeam() {
        return new ChainDepartment(SALES_TEAM, "영업1팀", DepartmentType.TEAM, 0);
    }

    private static ChainDepartment salesOffice() {
        return new ChainDepartment(SALES_OFFICE, "영업실", DepartmentType.OFFICE, 1);
    }

    private static SeatHolder head(long departmentId, long employeeId, boolean onLeave) {
        return new SeatHolder(departmentId, DutyType.HEAD, employeeId, onLeave);
    }

    private static SeatHolder deputy(long departmentId, long employeeId) {
        return new SeatHolder(departmentId, DutyType.DEPUTY_HEAD, employeeId, false);
    }

    private static ActingEmployee acting(long departmentId, int priority, long employeeId) {
        return new ActingEmployee(departmentId, priority, employeeId, false);
    }
}
