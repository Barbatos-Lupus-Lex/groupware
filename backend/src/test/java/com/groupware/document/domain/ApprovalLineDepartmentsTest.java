package com.groupware.document.domain;

import com.groupware.organization.DepartmentType;
import com.groupware.organization.DutyType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

public class ApprovalLineDepartmentsTest {

    private static final long DRAFTER = 1L;
    private static final long TEAM_HEAD = 10L;
    private static final long ACTING = 11L;
    private static final long DEPUTY = 12L;
    private static final long OFFICE_HEAD = 20L;
    private static final long DIVISION_HEAD = 30L;
    private static final long CEO = 40L;

    //기안자를 만듬
    private static final ApprovalLineDrafter STAFF = new ApprovalLineDrafter(DRAFTER, null);

    @Test
    @DisplayName("팀원이 실장 전결로 기안하면 팀장, 실장 순서로 결재선이 만들어진다.")
    void staffDraftUpToOffice() {
        List<ApprovalStep> steps = createApprovalLine(
                STAFF,
                chain(team(working(TEAM_HEAD), null, List.of())),
                DepartmentType.OFFICE
        );

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", "팀장", TEAM_HEAD, TEAM_HEAD),
                new ApprovalStep(2, "경영지원실", "실장", OFFICE_HEAD, OFFICE_HEAD)
        );
    }

    @Test
    @DisplayName("팀장이 휴직이면 직무대리가 결재하고, 원결재자는 팀장으로 남는다.")
    void actingApprovesWhenHeadOnLeave() {
        List<ApprovalStep> steps = createApprovalLine(
                STAFF, chain(team(onLeave(TEAM_HEAD), null, List.of(working(ACTING)))), DepartmentType.TEAM);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", "팀장", TEAM_HEAD, ACTING));
    }

    @Test
    @DisplayName("팀장이 휴직이고 직무대리가 없으면 부팀장이 결재하고, 원결재자는 팀장으로 남는다.")
    void deputyApprovesWhenHeadOnLeaveAndNoActing() {
        List<ApprovalStep> steps = createApprovalLine(
                STAFF, chain(team(onLeave(TEAM_HEAD), working(DEPUTY), List.of())), DepartmentType.TEAM);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", "팀장", TEAM_HEAD, DEPUTY));
    }

    @Test
    @DisplayName("부팀장이 기안하고 팀장이 휴직이면, 부팀장 본인은 건너뛰고 실장이 팀장 자리를 맡는다.")
    void drafterIsSkippedEvenAsCandidate() {
        ApprovalLineDrafter deputyDrafter = new ApprovalLineDrafter(DRAFTER, DutyType.DEPUTY_HEAD);

        List<ApprovalStep> steps = createApprovalLine(
                deputyDrafter, chain(team(onLeave(TEAM_HEAD), working(DRAFTER), List.of())), DepartmentType.TEAM);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", "팀장", TEAM_HEAD, OFFICE_HEAD));
    }

    @Test
    @DisplayName("팀장 자리가 비고 대신할 사람도 없으면 팀장 전결의 그 자리를 실장이 맡는다.")
    void upperHeadTakesVacantSeat() {
        List<ApprovalStep> steps = createApprovalLine(
                STAFF, chain(team(null, null, List.of())), DepartmentType.TEAM);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", "팀장", OFFICE_HEAD, OFFICE_HEAD));
    }

    @Test
    @DisplayName("실장 전결에서 팀장 자리를 실장이 맡으면 같은 결재자가 이어지므로 실장 칸 하나로 합친다.")
    void consecutiveSameApproverIsMerged() {
        List<ApprovalStep> steps = createApprovalLine(
                STAFF, chain(team(null, null, List.of())), DepartmentType.OFFICE);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "경영지원실", "실장", OFFICE_HEAD, OFFICE_HEAD));
    }

    @Test
    @DisplayName("대표이사가 대표 전결로 기안하면 결재할 위 자리가 없으므로 본인 결재 한 칸이 된다.")
    void ceoApprovesOwnDocument() {
        ApprovalLineDrafter ceo = new ApprovalLineDrafter(CEO, DutyType.HEAD);

        List<ApprovalStep> steps = createApprovalLine(ceo, List.of(company()), DepartmentType.COMPANY);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "회사", "대표이사", CEO, CEO));
    }

    @Test
    @DisplayName("부서 목록이 비어 있으면 결재선을 만들 수 없다.")
    void emptyDepartmentsAreRejected() {
        assertThatThrownBy(() -> new ApprovalLineDepartments(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static List<ApprovalStep> createApprovalLine(ApprovalLineDrafter drafter,
                                                         List<ApprovalLineDepartment> departments,
                                                         DepartmentType decisionLevel
    ) {
        return new ApprovalLineDepartments(departments).createApprovalLine(drafter, decisionLevel).steps();
    }

    private static List<ApprovalLineDepartment> chain(ApprovalLineDepartment team) {
        return List.of(team, office(), division(), company());
    }

    private static ApprovalLineDepartment team(
            ApprovalCandidate head,
            ApprovalCandidate deputyHead,
            List<ApprovalCandidate> acting
    ) {
        return new ApprovalLineDepartment("인사팀", DepartmentType.TEAM, head, deputyHead, acting);
    }

    private static ApprovalLineDepartment office() {
        return new ApprovalLineDepartment("경영지원실", DepartmentType.OFFICE, working(OFFICE_HEAD), null, List.of());
    }

    private static ApprovalLineDepartment division() {
        return new ApprovalLineDepartment("관리본부", DepartmentType.DIVISION, working(DIVISION_HEAD), null, List.of());
    }

    private static ApprovalLineDepartment company() {
        return new ApprovalLineDepartment("회사", DepartmentType.COMPANY, working(CEO), null, List.of());
    }

    private static ApprovalCandidate working(long employeeId) {
        return new ApprovalCandidate(employeeId, false);
    }

    private static ApprovalCandidate onLeave(long employeeId) {
        return new ApprovalCandidate(employeeId, true);
    }

}
