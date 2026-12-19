package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.code.ApprovalLineStatus;
import com.groupware.document.domain.code.ApproverType;
import com.groupware.organization.ActingEmployee;
import com.groupware.organization.ChainDepartment;
import com.groupware.organization.DepartmentType;
import com.groupware.organization.DutyType;
import com.groupware.organization.SeatHolder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

public class ApprovalLineDepartmentsTest {

    private static final long DRAFTER = 1L;
    private static final long TEAM_HEAD = 10L;
    private static final long ACTING = 11L;
    private static final long DEPUTY = 12L;
    private static final long NEXT_TEAM_HEAD = 13L;
    private static final long SECOND_ACTING = 14L;
    private static final long NEXT_DEPUTY = 15L;
    private static final long OFFICE_HEAD = 20L;
    private static final long DIVISION_HEAD = 30L;
    private static final long CEO = 40L;

    private static final long TEAM = 100L;
    private static final long OFFICE = 200L;
    private static final long DIVISION = 300L;
    private static final long COMPANY = 400L;

    private static final LocalDateTime SUBMITTED_AT = LocalDateTime.of(2026, 12, 15, 9, 30, 0);

    //기안자를 만듬
    private static final ApprovalLineDrafter STAFF = new ApprovalLineDrafter(DRAFTER, null);

    @Test
    @DisplayName("팀원이 실장 전결로 기안하면 팀장, 실장 순서로 결재선이 만들어진다.")
    void staffDraftUpToOffice() {
        List<ApprovalStep> steps = createApprovalLine(STAFF, List.of(head(TEAM_HEAD)), List.of(), DepartmentType.OFFICE);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장", TEAM_HEAD, TEAM_HEAD, ApproverType.HEAD),
                new ApprovalStep(2, "경영지원실", DepartmentType.OFFICE, "실장", OFFICE_HEAD, OFFICE_HEAD, ApproverType.HEAD)
        );
    }

    @Test
    @DisplayName("팀장이 휴직이면 직무대리가 결재하고, 원결재자는 팀장으로 남는다.")
    void actingApprovesWhenHeadOnLeave() {
        List<ApprovalStep> steps = createApprovalLine(
                STAFF, List.of(headOnLeave(TEAM_HEAD)), List.of(acting(1, ACTING)), DepartmentType.TEAM);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장", TEAM_HEAD, ACTING, ApproverType.ACTING));
    }

    @Test
    @DisplayName("팀장이 휴직이고 직무대리가 없으면 부팀장이 결재하고, 원결재자는 팀장으로 남는다.")
    void deputyApprovesWhenHeadOnLeaveAndNoActing() {
        List<ApprovalStep> steps = createApprovalLine(
                STAFF, List.of(headOnLeave(TEAM_HEAD), deputy(DEPUTY)), List.of(), DepartmentType.TEAM);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장", TEAM_HEAD, DEPUTY, ApproverType.DEPUTY_HEAD));
    }

    @Test
    @DisplayName("부팀장이 기안하고 팀장이 휴직이면, 부팀장 본인은 건너뛰고 실장이 팀장 자리를 맡는다.")
    void drafterIsSkippedEvenAsCandidate() {
        ApprovalLineDrafter deputyDrafter = new ApprovalLineDrafter(DRAFTER, DutyType.DEPUTY_HEAD);

        List<ApprovalStep> steps = createApprovalLine(
                deputyDrafter, List.of(headOnLeave(TEAM_HEAD), deputy(DRAFTER)), List.of(), DepartmentType.TEAM);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장", TEAM_HEAD, OFFICE_HEAD, ApproverType.PARENT_HEAD));
    }

    @Test
    @DisplayName("팀장 자리가 비고 대신할 사람도 없으면 팀장 전결의 그 자리를 실장이 맡는다.")
    void upperHeadTakesVacantSeat() {
        List<ApprovalStep> steps = createApprovalLine(STAFF, List.of(), List.of(), DepartmentType.TEAM);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장", OFFICE_HEAD, OFFICE_HEAD, ApproverType.PARENT_HEAD));
    }

    @Test
    @DisplayName("실장 전결에서 빈 팀장 자리를 실장이 맡으면, 같은 사람이어도 팀장 칸과 실장 칸을 따로 둔다.")
    void sameApproverKeepsEachSeat() {
        List<ApprovalStep> steps = createApprovalLine(STAFF, List.of(), List.of(), DepartmentType.OFFICE);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장", OFFICE_HEAD, OFFICE_HEAD, ApproverType.PARENT_HEAD),
                new ApprovalStep(2, "경영지원실", DepartmentType.OFFICE, "실장", OFFICE_HEAD, OFFICE_HEAD, ApproverType.HEAD)
        );
    }

    @Test
    @DisplayName("실장 전결에서 팀장이 휴직이고 대신할 사람이 없으면, 실장이 팀장 칸도 맡고 그 칸의 원결재자는 팀장으로 남는다.")
    void upperHeadHoldsSeatOfHeadOnLeave() {
        List<ApprovalStep> steps = createApprovalLine(
                STAFF, List.of(headOnLeave(TEAM_HEAD)), List.of(), DepartmentType.OFFICE);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장", TEAM_HEAD, OFFICE_HEAD, ApproverType.PARENT_HEAD),
                new ApprovalStep(2, "경영지원실", DepartmentType.OFFICE, "실장", OFFICE_HEAD, OFFICE_HEAD, ApproverType.HEAD)
        );
    }

    @Test
    @DisplayName("팀장이 팀장 전결로 기안하면 한 단계 위 실장 칸 하나로 끝나고, 그 칸은 부서 유형 OFFICE와 결재자 유형 HEAD로 담긴다.")
    void teamHeadDraftEndsOneLevelUp() {
        ApprovalLineDrafter teamHead = new ApprovalLineDrafter(TEAM_HEAD, DutyType.HEAD);

        List<ApprovalStep> steps = createApprovalLine(teamHead, List.of(head(TEAM_HEAD)), List.of(), DepartmentType.TEAM);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "경영지원실", DepartmentType.OFFICE, "실장", OFFICE_HEAD, OFFICE_HEAD, ApproverType.HEAD));
    }

    @Test
    @DisplayName("대표이사가 대표 전결로 기안하면 결재할 위 자리가 없으므로 본인 결재 한 칸이 된다.")
    void ceoApprovesOwnDocument() {
        ApprovalLineDrafter ceo = new ApprovalLineDrafter(CEO, DutyType.HEAD);

        List<ApprovalStep> steps = new ApprovalLineDepartments(
                List.of(new ChainDepartment(COMPANY, "회사", DepartmentType.COMPANY, 0)),
                List.of(new SeatHolder(COMPANY, DutyType.HEAD, CEO, false)),
                List.of())
                .createApprovalLine(ceo, DepartmentType.COMPANY).steps();

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "회사", DepartmentType.COMPANY, "대표이사", CEO, CEO, ApproverType.DRAFTER));
    }

    @Test
    @DisplayName("결재할 사람이 아무도 없으면 기안자 부서에 본인 결재 한 칸을 두고, 결재자 유형은 DRAFTER다.")
    void selfApprovalWhenNobodyCanApprove() {
        List<ApprovalStep> steps = new ApprovalLineDepartments(chain(), List.of(), List.of())
                .createApprovalLine(STAFF, DepartmentType.TEAM).steps();

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", DepartmentType.TEAM, null, DRAFTER, DRAFTER, ApproverType.DRAFTER));
    }

    @Test
    @DisplayName("부서 목록이 비어 있으면 결재선을 만들 수 없다.")
    void emptyDepartmentsAreRejected() {
        assertThatThrownBy(() -> new ApprovalLineDepartments(List.of(), List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("부서 체인이 위에서부터 거꾸로 와도 기안자 부서부터 위로 차례대로 결재선을 만든다.")
    void ordersDepartmentsFromDrafterUpward() {
        List<ApprovalStep> steps = new ApprovalLineDepartments(
                List.of(company(), division(), office(), team()),
                withUpperHeads(List.of(head(TEAM_HEAD))),
                List.of())
                .createApprovalLine(STAFF, DepartmentType.OFFICE).steps();

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장", TEAM_HEAD, TEAM_HEAD, ApproverType.HEAD),
                new ApprovalStep(2, "경영지원실", DepartmentType.OFFICE, "실장", OFFICE_HEAD, OFFICE_HEAD, ApproverType.HEAD)
        );
    }

    @Test
    @DisplayName("직무대리가 순위와 다른 차례로 와도 1순위 직무대리가 결재한다.")
    void actingCandidatesAreOrderedByPriority() {
        List<ApprovalStep> steps = createApprovalLine(
                STAFF, List.of(headOnLeave(TEAM_HEAD)), List.of(acting(2, SECOND_ACTING), acting(1, ACTING)), DepartmentType.TEAM);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장", TEAM_HEAD, ACTING, ApproverType.ACTING));
    }

    @Test
    @DisplayName("팀장 행이 없고 부팀장만 있으면 부팀장이 그 부서 자리를 맡는다.")
    void deputyTakesSeatWhenNoHead() {
        List<ApprovalStep> steps = createApprovalLine(STAFF, List.of(deputy(DEPUTY)), List.of(), DepartmentType.TEAM);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장", DEPUTY, DEPUTY, ApproverType.DEPUTY_HEAD));
    }

    @Test
    @DisplayName("문서담당이 기안해도 결재 자리가 아니므로 평사원처럼 팀장부터 결재선이 시작된다.")
    void documentHandlerDraftsLikeStaff() {
        ApprovalLineDrafter documentHandler = new ApprovalLineDrafter(DRAFTER, DutyType.DOCUMENT_HANDLER);

        List<ApprovalStep> steps = createApprovalLine(documentHandler, List.of(head(TEAM_HEAD)), List.of(), DepartmentType.OFFICE);

        assertThat(steps).containsExactly(
                new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장", TEAM_HEAD, TEAM_HEAD, ApproverType.HEAD),
                new ApprovalStep(2, "경영지원실", DepartmentType.OFFICE, "실장", OFFICE_HEAD, OFFICE_HEAD, ApproverType.HEAD)
        );
    }

    @Test
    @DisplayName("상신하는 날짜에 한 부서의 팀장이 둘로 조회되면 APPROVAL_LINE_UNAVAILABLE로 거절한다.")
    void rejectsTwoHeadsInOneDepartment() {
        assertThatThrownBy(() -> new ApprovalLineDepartments(
                chain(), withUpperHeads(List.of(head(TEAM_HEAD), head(NEXT_TEAM_HEAD))), List.of()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.APPROVAL_LINE_UNAVAILABLE);
    }

    @Test
    @DisplayName("상신하는 날짜에 한 부서의 부팀장이 둘로 조회되면 APPROVAL_LINE_UNAVAILABLE로 거절한다.")
    void rejectsTwoDeputiesInOneDepartment() {
        assertThatThrownBy(() -> new ApprovalLineDepartments(
                chain(), withUpperHeads(List.of(deputy(DEPUTY), deputy(NEXT_DEPUTY))), List.of()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.APPROVAL_LINE_UNAVAILABLE);
    }


    @Test
    @DisplayName("상신하면 첫 칸은 차례이고 도착 시각이 상신 시각이며, 나머지 칸은 대기이고 도착 시각이 없다.")
    void firstStepIsCurrentAndOthersAreWaiting() {
        ApprovalLine approvalLine = approvalLine(STAFF, List.of(head(TEAM_HEAD)), List.of(), DepartmentType.OFFICE);

        List<ApprovalLineStep> lineSteps = approvalLine.toApprovalLineSteps(SUBMITTED_AT);

        assertThat(lineSteps)
                .extracting(lineStep -> lineStep.getStatus(), lineStep -> lineStep.getArrivedAt())
                .containsExactly(
                        tuple(ApprovalLineStatus.CURRENT, SUBMITTED_AT),
                        tuple(ApprovalLineStatus.WAITING, null)
                );
    }

    @Test
    @DisplayName("팀장이 휴직이면 결재 칸에 원결재자는 팀장, 결재자는 직무대리로 그대로 담긴다.")
    void copiesStepValuesWithoutSwapping() {
        ApprovalLine approvalLine = approvalLine(
                STAFF, List.of(headOnLeave(TEAM_HEAD)), List.of(acting(1, ACTING)), DepartmentType.TEAM);

        List<ApprovalLineStep> lineSteps = approvalLine.toApprovalLineSteps(SUBMITTED_AT);

        assertThat(lineSteps)
                .extracting(
                        lineStep -> lineStep.getStep(),
                        lineStep -> lineStep.getStepDepartmentName(),
                        lineStep -> lineStep.getStepDepartmentType(),
                        lineStep -> lineStep.getStepDutyName(),
                        lineStep -> lineStep.getOriginalApproverEmployeeId(),
                        lineStep -> lineStep.getApproverEmployeeId(),
                        lineStep -> lineStep.getApproverType()
                )
                .containsExactly(tuple(1, "인사팀", DepartmentType.TEAM, "팀장", TEAM_HEAD, ACTING, ApproverType.ACTING));
    }

    private static ApprovalLine approvalLine(ApprovalLineDrafter drafter,
                                             List<SeatHolder> teamSeats,
                                             List<ActingEmployee> teamActing,
                                             DepartmentType decisionLevel
    ) {
        return new ApprovalLineDepartments(chain(), withUpperHeads(teamSeats), teamActing)
                .createApprovalLine(drafter, decisionLevel);
    }

    private static List<ApprovalStep> createApprovalLine(ApprovalLineDrafter drafter,
                                                         List<SeatHolder> teamSeats,
                                                         List<ActingEmployee> teamActing,
                                                         DepartmentType decisionLevel
    ) {
        return approvalLine(drafter, teamSeats, teamActing, decisionLevel).steps();
    }

    private static List<ChainDepartment> chain() {
        return List.of(team(), office(), division(), company());
    }

    private static List<SeatHolder> withUpperHeads(List<SeatHolder> teamSeats) {
        List<SeatHolder> seats = new ArrayList<>(teamSeats);
        seats.add(new SeatHolder(OFFICE, DutyType.HEAD, OFFICE_HEAD, false));
        seats.add(new SeatHolder(DIVISION, DutyType.HEAD, DIVISION_HEAD, false));
        seats.add(new SeatHolder(COMPANY, DutyType.HEAD, CEO, false));
        return seats;
    }

    private static ChainDepartment team() {
        return new ChainDepartment(TEAM, "인사팀", DepartmentType.TEAM, 0);
    }

    private static ChainDepartment office() {
        return new ChainDepartment(OFFICE, "경영지원실", DepartmentType.OFFICE, 1);
    }

    private static ChainDepartment division() {
        return new ChainDepartment(DIVISION, "관리본부", DepartmentType.DIVISION, 2);
    }

    private static ChainDepartment company() {
        return new ChainDepartment(COMPANY, "회사", DepartmentType.COMPANY, 3);
    }

    private static SeatHolder head(long employeeId) {
        return new SeatHolder(TEAM, DutyType.HEAD, employeeId, false);
    }

    private static SeatHolder headOnLeave(long employeeId) {
        return new SeatHolder(TEAM, DutyType.HEAD, employeeId, true);
    }

    private static SeatHolder deputy(long employeeId) {
        return new SeatHolder(TEAM, DutyType.DEPUTY_HEAD, employeeId, false);
    }

    private static ActingEmployee acting(int priority, long employeeId) {
        return new ActingEmployee(TEAM, priority, employeeId, false);
    }

}
