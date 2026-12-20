package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.code.ApprovalLineStatus;
import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.code.ApproverType;
import com.groupware.document.domain.code.DocumentStatus;
import com.groupware.document.domain.history.ApprovalHistory;
import com.groupware.document.domain.history.DocumentEventType;
import com.groupware.document.domain.process.*;
import com.groupware.document.domain.value.ApproverSignature;
import com.groupware.document.domain.value.DocumentNumber;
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
    private static final LocalDateTime REJECTED_AT = LocalDateTime.of(2026, 12, 16, 15, 0);
    private static final String REJECTION_REASON = "예산 근거를 붙여 주세요";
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
        ApprovalOutcome outcome = document.approve(process, SESSION_LOGIN_HISTORY_ID);

        assertThat(outcome).isInstanceOf(ApprovalResult.class);
        ApprovalResult result = (ApprovalResult) outcome;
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
        ApprovalOutcome outcome = document.approve(process, SESSION_LOGIN_HISTORY_ID);

        assertThat(processType).isEqualTo(ApprovalProcessType.PROXY);
        assertThat(outcome.approvedStep().getApproverEmployeeId()).isEqualTo(LEE_OFFICE_HEAD_ID);
        assertThat(outcome.approvedStep().getProcess()).isEqualTo(process);
        assertThat(outcome.history().businessActorEmployeeId()).isEqualTo(PARK_PROXY_ID);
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
        Document document = Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                        7L, DocumentStatus.COMPLETED, 1L, "출장 신청",
                        DRAFTER_ID, "DEPARTMENT", false, null, null, 6, 1, DEPARTMENT_ID, DEPARTMENT_ID, SUBMITTED_AT),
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
        Document document = Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                        7L, DocumentStatus.COMPLETED, 1L, "출장 신청",
                        DRAFTER_ID, "DEPARTMENT", false, null, null, 6, 1, DEPARTMENT_ID, DEPARTMENT_ID, SUBMITTED_AT),
                new ApprovalLineSteps(List.of()));

        ApprovalProcess process = new ApprovalProcess(LEE_OFFICE_HEAD_ID, ApprovalProcessType.SELF, APPROVED_AT,
                null, LEE_SIGNATURE);

        assertThatThrownBy(() -> document.approve(process, SESSION_LOGIN_HISTORY_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_IN_PROGRESS);
    }

    @Test
    @DisplayName("마지막 칸인 정본부장이 승인하면 도착할 칸 없이 마지막 승인(FinalApproval)이 되고, 이력은 3칸의 마지막 승인(FINAL_APPROVED)이다.")
    void lastApproverApprovesAsFinalApproval() {
        Document document = inProgressDocument(1, lastStepIsCurrent());

        ApprovalOutcome outcome = document.approve(jungProcess(APPROVED_AT), SESSION_LOGIN_HISTORY_ID);

        assertThat(outcome).isInstanceOf(FinalApproval.class);
        assertThat(outcome.approvedStep().getStep()).isEqualTo(3);
        assertThat(outcome.approvedStep().getStatus()).isEqualTo(ApprovalLineStatus.APPROVED);
        assertThat(outcome.history()).isEqualTo(new ApprovalHistory(
                DocumentEventType.FINAL_APPROVED, 3, JUNG_DIVISION_HEAD_ID, SESSION_LOGIN_HISTORY_ID));
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
    }

    @Test
    @DisplayName("마지막 승인으로 완료하면 문서는 완료(COMPLETED)가 되고, 문서 번호가 붙으며, 완료 시각은 정본부장의 승인 시각이다.")
    void completesWithDocumentNumberAtApprovedTime() {
        Document document = inProgressDocument(1, lastStepIsCurrent());
        FinalApproval finalApproval = (FinalApproval) document.approve(jungProcess(APPROVED_AT),
                SESSION_LOGIN_HISTORY_ID);
        DocumentNumber documentNumber = new DocumentNumber("인사팀", 2026, 42);

        document.complete(finalApproval, documentNumber);

        assertThat(document.getStatus()).isEqualTo(DocumentStatus.COMPLETED);
        assertThat(document.getDocumentNumber()).isEqualTo(documentNumber);
        assertThat(document.getCompletedAt()).isEqualTo(APPROVED_AT);
    }

    @Test
    @DisplayName("이미 완료한 문서를 다시 완료하거나, 문서 번호의 연도가 승인한 해와 다르면 프로그램 오류로 막는다.")
    void completeGuardsStateAndYear() {
        Document completed = inProgressDocument(1, lastStepIsCurrent());
        FinalApproval finalApproval = (FinalApproval) completed.approve(jungProcess(APPROVED_AT),
                SESSION_LOGIN_HISTORY_ID);
        completed.complete(finalApproval, new DocumentNumber("인사팀", 2026, 42));

        Document document = inProgressDocument(1, lastStepIsCurrent());
        FinalApproval otherFinalApproval = (FinalApproval) document.approve(jungProcess(APPROVED_AT),
                SESSION_LOGIN_HISTORY_ID);

        assertThatThrownBy(() -> completed.complete(finalApproval, new DocumentNumber("인사팀", 2026, 43)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> document.complete(otherFinalApproval, new DocumentNumber("인사팀", 2027, 1)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("다른 문서의 마지막 승인으로는 완료할 수 없다. 이 문서는 아직 2칸 이실장 차례다.")
    void completeRejectsFinalApprovalOfOtherStep() {
        Document lastStepDocument = inProgressDocument(1, lastStepIsCurrent());
        FinalApproval finalApproval = (FinalApproval) lastStepDocument.approve(jungProcess(APPROVED_AT),
                SESSION_LOGIN_HISTORY_ID);
        Document document = inProgressDocument(1, steps(LEE_SEAT));

        assertThatThrownBy(() -> document.complete(finalApproval, new DocumentNumber("인사팀", 2026, 42)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("지금 차례인 이실장이 사유를 적어 반려하면 이실장 칸은 반려, 기다리던 정본부장 칸은 중단, 문서는 반려(REJECTED)가 되고, 이력은 2칸의 반려이며 작업본 저장 시각은 반려 시각이다.")
    void approverRejectsAndWaitingStepsStop() {
        Document document = inProgressDocument(1, steps(LEE_SEAT));

        ApprovalProcessType processType = document.checkApprovableBy(LEE_OFFICE_HEAD_ID, 1, List.of());
        ApprovalProcess process = new ApprovalProcess(LEE_OFFICE_HEAD_ID, processType, REJECTED_AT,
                REJECTION_REASON, LEE_SIGNATURE);
        RejectionResult result = document.reject(process, SESSION_LOGIN_HISTORY_ID);

        assertThat(result.rejectedStep().getStep()).isEqualTo(2);
        assertThat(result.rejectedStep().getStatus()).isEqualTo(ApprovalLineStatus.REJECTED);
        assertThat(result.rejectedStep().getProcess()).isEqualTo(process);
        assertThat(result.stoppedSteps()).hasSize(1);
        assertThat(result.stoppedSteps().getFirst().getStep()).isEqualTo(3);
        assertThat(result.stoppedSteps().getFirst().getStatus()).isEqualTo(ApprovalLineStatus.STOPPED);
        assertThat(result.stoppedSteps().getFirst().getProcess()).isNull();
        assertThat(result.history()).isEqualTo(new ApprovalHistory(
                DocumentEventType.REJECTED, 2, LEE_OFFICE_HEAD_ID, SESSION_LOGIN_HISTORY_ID));
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.REJECTED);
        assertThat(document.getWorkingSavedAt()).isEqualTo(REJECTED_AT);
    }

    @Test
    @DisplayName("마지막 칸인 정본부장이 반려하면 중단할 칸이 없고, 이력은 3칸의 반려다.")
    void lastApproverRejectsWithNoStepToStop() {
        Document document = inProgressDocument(1, lastStepIsCurrent());
        ApprovalProcess process = new ApprovalProcess(JUNG_DIVISION_HEAD_ID, ApprovalProcessType.SELF, REJECTED_AT,
                REJECTION_REASON, new ApproverSignature("정본부장", "경영본부", "전무", "본부장"));

        RejectionResult result = document.reject(process, SESSION_LOGIN_HISTORY_ID);

        assertThat(result.rejectedStep().getStep()).isEqualTo(3);
        assertThat(result.stoppedSteps()).isEmpty();
        assertThat(result.history()).isEqualTo(new ApprovalHistory(
                DocumentEventType.REJECTED, 3, JUNG_DIVISION_HEAD_ID, SESSION_LOGIN_HISTORY_ID));
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.REJECTED);
    }

    @Test
    @DisplayName("이실장의 대결자 박부장이 반려하면 대결(PROXY)이고, 칸의 결재자는 이실장 그대로이며 이력의 행위자는 박부장이다.")
    void proxyRejectsForApprover() {
        Document document = inProgressDocument(1, steps(LEE_SEAT));

        ApprovalProcessType processType = document.checkApprovableBy(PARK_PROXY_ID, 1, List.of(PARK_PROXY_ID));
        ApprovalProcess process = new ApprovalProcess(PARK_PROXY_ID, processType, REJECTED_AT, REJECTION_REASON,
                PARK_SIGNATURE);
        RejectionResult result = document.reject(process, SESSION_LOGIN_HISTORY_ID);

        assertThat(processType).isEqualTo(ApprovalProcessType.PROXY);
        assertThat(result.rejectedStep().getApproverEmployeeId()).isEqualTo(LEE_OFFICE_HEAD_ID);
        assertThat(result.rejectedStep().getProcess()).isEqualTo(process);
        assertThat(result.history().businessActorEmployeeId()).isEqualTo(PARK_PROXY_ID);
    }

    @Test
    @DisplayName("결재 중이 아닌 문서에 반려를 부르면 DOCUMENT_NOT_IN_PROGRESS로 거절하고, 문서 상태는 그대로다.")
    void rejectOnNotInProgressDocumentIsRefused() {
        Document document = Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                        7L, DocumentStatus.COMPLETED, 1L, "출장 신청",
                        DRAFTER_ID, "DEPARTMENT", false, null, null, 6, 1, DEPARTMENT_ID, DEPARTMENT_ID, SUBMITTED_AT),
                new ApprovalLineSteps(List.of()));
        ApprovalProcess process = new ApprovalProcess(LEE_OFFICE_HEAD_ID, ApprovalProcessType.SELF, REJECTED_AT,
                REJECTION_REASON, LEE_SIGNATURE);

        assertThatThrownBy(() -> document.reject(process, SESSION_LOGIN_HISTORY_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_IN_PROGRESS);
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.COMPLETED);
    }

    @Test
    @DisplayName("2칸을 대결로 처리한 박부장이 3칸 정본부장 차례에 다시 누르면, DOCUMENT_NOT_FOUND가 아니라 NOT_APPROVAL_TURN으로 거절한다.")
    void proxyWhoAlreadyProcessedGetsNotApprovalTurn() {
        Document document = inProgressDocument(1, new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.APPROVED, SUBMITTED_AT, KIM_TEAM_HEAD_ID),
                ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.APPROVED, SUBMITTED_AT, PARK_PROXY_ID),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.CURRENT, FIRST_APPROVED_AT))));

        assertThatThrownBy(() -> document.checkApprovableBy(PARK_PROXY_ID, 1, List.of()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_APPROVAL_TURN);
    }

    @Test
    @DisplayName("결재 중인 문서를 이번 회차 결재 칸 없이 복원하면 IllegalArgumentException으로 막는다.")
    void inProgressDocumentRequiresCurrentRoundSteps() {
        ApprovalLineSteps noSteps = new ApprovalLineSteps(List.of());

        assertThatThrownBy(() -> inProgressDocument(1, noSteps))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private ApprovalProcess jungProcess(LocalDateTime approvedAt) {
        return new ApprovalProcess(JUNG_DIVISION_HEAD_ID, ApprovalProcessType.SELF, approvedAt, null,
                new ApproverSignature("정본부장", "경영본부", "전무", "본부장"));
    }

    private ApprovalLineSteps lastStepIsCurrent() {
        return new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.APPROVED, SUBMITTED_AT),
                ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.APPROVED, SUBMITTED_AT),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.CURRENT, FIRST_APPROVED_AT)));
    }

    private Document inProgressDocument(int submissionRound, ApprovalLineSteps steps) {
        return Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                7L, DocumentStatus.IN_PROGRESS, 1L, "출장 신청",
                DRAFTER_ID, "DEPARTMENT", false, null, null, 4, submissionRound, DEPARTMENT_ID, DEPARTMENT_ID,
                SUBMITTED_AT), steps);
    }

    private ApprovalLineSteps steps(ApprovalStep currentSeat) {
        return new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.APPROVED, SUBMITTED_AT),
                ApprovalLineStep.restore(currentSeat, ApprovalLineStatus.CURRENT, FIRST_APPROVED_AT),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.WAITING, null)));
    }
}
