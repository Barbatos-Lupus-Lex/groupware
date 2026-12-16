package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.organization.DepartmentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class DocumentApprovalTest {

    private static final long DRAFTER_ID = 1L;
    private static final long KIM_TEAM_HEAD_ID = 11L;
    private static final long LEE_OFFICE_HEAD_ID = 12L;
    private static final long JUNG_DIVISION_HEAD_ID = 13L;
    private static final long PARK_PROXY_ID = 21L;
    private static final long CHOI_EMPLOYEE_ID = 22L;
    private static final long SESSION_LOGIN_HISTORY_ID = 101L;
    private static final long DEPARTMENT_ID = 10L;
    private static final LocalDateTime SUBMITTED_AT = LocalDateTime.of(2026, 12, 15, 9, 30);
    private static final LocalDateTime FIRST_APPROVED_AT = LocalDateTime.of(2026, 12, 15, 10, 0);
    private static final LocalDateTime APPROVED_AT = LocalDateTime.of(2026, 12, 16, 14, 0);
    private static final ApproverSignature LEE_SIGNATURE = new ApproverSignature("이실장", "경영지원실", "이사", "실장");
    private static final ApproverSignature PARK_SIGNATURE = new ApproverSignature("박부장", "경영지원실", "부장", null);

    private static final ApprovalStep KIM_SEAT = new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장",
            KIM_TEAM_HEAD_ID, KIM_TEAM_HEAD_ID, ApproverType.HEAD);
    private static final ApprovalStep LEE_SEAT = new ApprovalStep(2, "경영지원실", DepartmentType.OFFICE, "실장",
            LEE_OFFICE_HEAD_ID, LEE_OFFICE_HEAD_ID, ApproverType.HEAD);
    private static final ApprovalStep JUNG_SEAT = new ApprovalStep(3, "경영본부", DepartmentType.DIVISION, "본부장",
            JUNG_DIVISION_HEAD_ID, JUNG_DIVISION_HEAD_ID, ApproverType.HEAD);

    @Test
    @DisplayName("지금 차례인 이실장이 직접 승인하면 본인 승인(SELF)이고, 이실장 칸은 승인, 정본부장 칸은 지금 차례가 되며 이력은 2칸의 승인이다.")
    void approverHimselfApprovesAndTurnMovesToNextStep() {
        Document document = inProgressDocument(1, steps(LEE_SEAT));

        ApprovalProcessType processType = document.checkApprovableBy(LEE_OFFICE_HEAD_ID, 1, List.of());
        ApprovalProcess process = new ApprovalProcess(LEE_OFFICE_HEAD_ID, processType, APPROVED_AT, "좋습니다",
                LEE_SIGNATURE);
        ApprovalResult result = document.approve(process, SESSION_LOGIN_HISTORY_ID);

        assertThat(processType).isEqualTo(ApprovalProcessType.SELF);
        assertThat(result.approvedStep().getStep()).isEqualTo(2);
        assertThat(result.approvedStep().getStatus()).isEqualTo(ApprovalLineStatus.APPROVED);
        assertThat(result.approvedStep().getProcess()).isEqualTo(process);
        assertThat(result.arrivedStep().getStep()).isEqualTo(3);
        assertThat(result.arrivedStep().getStatus()).isEqualTo(ApprovalLineStatus.CURRENT);
        assertThat(result.arrivedStep().getArrivedAt()).isEqualTo(APPROVED_AT);
        assertThat(result.history()).isEqualTo(new ApprovalHistory(
                DocumentEventType.APPROVED, 2, LEE_OFFICE_HEAD_ID, SESSION_LOGIN_HISTORY_ID));
    }

    @Test
    @DisplayName("이실장의 대결자 박부장이 승인하면 대결(PROXY)이고, 칸의 결재자는 이실장 그대로이며 실제 처리자·서명·이력의 행위자는 박부장이다.")
    void proxyApprovesForApprover() {
        Document document = inProgressDocument(1, steps(LEE_SEAT));

        ApprovalProcessType processType = document.checkApprovableBy(PARK_PROXY_ID, 1, List.of(PARK_PROXY_ID));
        ApprovalProcess process = new ApprovalProcess(PARK_PROXY_ID, processType, APPROVED_AT, null, PARK_SIGNATURE);
        ApprovalResult result = document.approve(process, SESSION_LOGIN_HISTORY_ID);

        assertThat(processType).isEqualTo(ApprovalProcessType.PROXY);
        assertThat(result.approvedStep().getApproverEmployeeId()).isEqualTo(LEE_OFFICE_HEAD_ID);
        assertThat(result.approvedStep().getProcess()).isEqualTo(process);
        assertThat(result.history().businessActorEmployeeId()).isEqualTo(PARK_PROXY_ID);
    }

    @Test
    @DisplayName("실장이 휴직해 정본부장이 실장 칸을 맡았으면(PARENT_HEAD), 대결 배정을 찾을 결재자는 원결재자 이실장이 아니라 정본부장이다.")
    void currentApproverOfParentHeadSeatIsSeatHolder() {
        ApprovalStep parentHeadSeat = new ApprovalStep(2, "경영지원실", DepartmentType.OFFICE, "실장",
                LEE_OFFICE_HEAD_ID, JUNG_DIVISION_HEAD_ID, ApproverType.PARENT_HEAD);
        Document document = inProgressDocument(1, steps(parentHeadSeat));

        assertThat(document.currentApproverEmployeeId()).isEqualTo(Optional.of(JUNG_DIVISION_HEAD_ID));
    }

    @Test
    @DisplayName("대결 배정이 박부장과 최대리로 겹쳐 있어도, 이실장 본인이 누르면 본인 승인(SELF)이다(겹침본인-가).")
    void approverHimselfIsSelfEvenWhenProxiesOverlap() {
        Document document = inProgressDocument(1, steps(LEE_SEAT));

        ApprovalProcessType processType = document.checkApprovableBy(LEE_OFFICE_HEAD_ID, 1,
                List.of(PARK_PROXY_ID, CHOI_EMPLOYEE_ID));

        assertThat(processType).isEqualTo(ApprovalProcessType.SELF);
    }

    @Test
    @DisplayName("대결 배정이 박부장과 최대리로 겹쳐 있으면, 대결자 박부장의 승인은 PROXY_ASSIGNMENT_OVERLAPPED로 거절한다.")
    void proxyIsRejectedWhenProxiesOverlap() {
        Document document = inProgressDocument(1, steps(LEE_SEAT));

        assertThatThrownBy(() -> document.checkApprovableBy(PARK_PROXY_ID, 1,
                List.of(PARK_PROXY_ID, CHOI_EMPLOYEE_ID)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.PROXY_ASSIGNMENT_OVERLAPPED);
    }

    @Test
    @DisplayName("결재선과 관계없는 최대리가 누르면, 회차가 달라도 DOCUMENT_NOT_FOUND로 거절해 문서가 있는지 알리지 않는다.")
    void unrelatedEmployeeGetsNotFoundBeforeRoundCheck() {
        Document document = inProgressDocument(2, steps(LEE_SEAT));

        assertThatThrownBy(() -> document.checkApprovableBy(CHOI_EMPLOYEE_ID, 1, List.of()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_FOUND);
    }

    @Test
    @DisplayName("이실장이 1회차 화면에서 누른 사이 2회차로 재상신되었으면 DOCUMENT_RESUBMITTED로 거절한다.")
    void staleRoundIsRejectedAsResubmitted() {
        Document document = inProgressDocument(2, steps(LEE_SEAT));

        assertThatThrownBy(() -> document.checkApprovableBy(LEE_OFFICE_HEAD_ID, 1, List.of()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_RESUBMITTED);
    }

    @Test
    @DisplayName("완료된 문서는 결재선의 이실장이 눌러도 DOCUMENT_NOT_IN_PROGRESS로 거절하고, 대결 배정을 찾을 결재자도 없다.")
    void completedDocumentCannotBeApproved() {
        Document document = Document.restoreWithCurrentRoundSteps(7L, DocumentStatus.COMPLETED, 1L, "출장 신청",
                DRAFTER_ID, "DEPARTMENT", false, null, null, 6, 1, DEPARTMENT_ID, DEPARTMENT_ID, SUBMITTED_AT,
                new ApprovalLineSteps(List.of(
                        ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.APPROVED, SUBMITTED_AT),
                        ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.APPROVED, FIRST_APPROVED_AT),
                        ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.APPROVED, APPROVED_AT))));

        assertThat(document.currentApproverEmployeeId()).isEqualTo(Optional.empty());
        assertThatThrownBy(() -> document.checkApprovableBy(LEE_OFFICE_HEAD_ID, 1, List.of()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_IN_PROGRESS);
    }

    @Test
    @DisplayName("아직 차례가 오지 않은 정본부장이 누르면 NOT_APPROVAL_TURN으로 거절한다.")
    void laterApproverIsNotOnTurn() {
        Document document = inProgressDocument(1, steps(LEE_SEAT));

        assertThatThrownBy(() -> document.checkApprovableBy(JUNG_DIVISION_HEAD_ID, 1, List.of()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_APPROVAL_TURN);
    }

    @Test
    @DisplayName("기안자 박사원이 이실장의 대결자로 배정되어 있어도 자기 문서는 대결하지 못하고 NOT_APPROVAL_TURN으로 거절한다.")
    void drafterCannotApproveOwnDocumentAsProxy() {
        Document document = inProgressDocument(1, steps(LEE_SEAT));

        assertThatThrownBy(() -> document.checkApprovableBy(DRAFTER_ID, 1, List.of(DRAFTER_ID)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_APPROVAL_TURN);
    }

    @Test
    @DisplayName("결재 중이 아닌 문서에 승인을 부르면 DOCUMENT_NOT_IN_PROGRESS로 거절한다.")
    void approveOnNotInProgressDocumentIsRejected() {
        Document document = Document.restoreWithCurrentRoundSteps(7L, DocumentStatus.COMPLETED, 1L, "출장 신청",
                DRAFTER_ID, "DEPARTMENT", false, null, null, 6, 1, DEPARTMENT_ID, DEPARTMENT_ID, SUBMITTED_AT,
                new ApprovalLineSteps(List.of()));

        ApprovalProcess process = new ApprovalProcess(LEE_OFFICE_HEAD_ID, ApprovalProcessType.SELF, APPROVED_AT,
                null, LEE_SIGNATURE);

        assertThatThrownBy(() -> document.approve(process, SESSION_LOGIN_HISTORY_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_IN_PROGRESS);
    }

    private Document inProgressDocument(int submissionRound, ApprovalLineSteps steps) {
        return Document.restoreWithCurrentRoundSteps(7L, DocumentStatus.IN_PROGRESS, 1L, "출장 신청",
                DRAFTER_ID, "DEPARTMENT", false, null, null, 4, submissionRound, DEPARTMENT_ID, DEPARTMENT_ID,
                SUBMITTED_AT, steps);
    }

    private ApprovalLineSteps steps(ApprovalStep currentSeat) {
        return new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.APPROVED, SUBMITTED_AT),
                ApprovalLineStep.restore(currentSeat, ApprovalLineStatus.CURRENT, FIRST_APPROVED_AT),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.WAITING, null)));
    }
}
