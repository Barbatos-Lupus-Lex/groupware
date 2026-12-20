package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.code.ApprovalLineStatus;
import com.groupware.document.domain.code.ApproverType;
import com.groupware.document.domain.code.DocumentStatus;
import com.groupware.document.domain.history.DocumentEventType;
import com.groupware.document.domain.history.DocumentHistory;
import com.groupware.document.domain.process.Withdrawal;
import com.groupware.document.domain.process.WithdrawalResult;
import com.groupware.organization.DepartmentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentWithdrawalTest {

    private static final long DRAFTER_ID = 1L;
    private static final long KIM_TEAM_HEAD_ID = 11L;
    private static final long LEE_OFFICE_HEAD_ID = 12L;
    private static final long JUNG_DIVISION_HEAD_ID = 13L;
    private static final long CHOI_EMPLOYEE_ID = 22L;
    private static final long SESSION_LOGIN_HISTORY_ID = 101L;
    private static final long DEPARTMENT_ID = 10L;
    private static final LocalDateTime SUBMITTED_AT = LocalDateTime.of(2026, 12, 18, 9, 30);
    private static final LocalDateTime APPROVED_AT = LocalDateTime.of(2026, 12, 18, 10, 0);
    private static final LocalDateTime WITHDRAWN_AT = LocalDateTime.of(2026, 12, 19, 11, 0);
    private static final String WITHDRAWAL_REASON = "첨부 자료를 빠뜨렸습니다";

    private static final ApprovalStep KIM_SEAT = new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장",
            KIM_TEAM_HEAD_ID, KIM_TEAM_HEAD_ID, ApproverType.HEAD);
    private static final ApprovalStep LEE_SEAT = new ApprovalStep(2, "경영지원실", DepartmentType.OFFICE, "실장",
            LEE_OFFICE_HEAD_ID, LEE_OFFICE_HEAD_ID, ApproverType.HEAD);
    private static final ApprovalStep JUNG_SEAT = new ApprovalStep(3, "경영본부", DepartmentType.DIVISION, "본부장",
            JUNG_DIVISION_HEAD_ID, JUNG_DIVISION_HEAD_ID, ApproverType.HEAD);

    @Test
    @DisplayName("아무도 승인하지 않은 문서를 기안자가 회수하면 세 칸이 모두 중단되고(도착 시각은 그대로), 문서는 임시저장(DRAFT), 작업본 저장 시각은 회수 시각이 되며, 이력은 사유가 있는 회수다.")
    void drafterWithdrawsBeforeAnyApproval() {
        Document document = inProgressDocument(1, noApprovalYet());

        WithdrawalResult result = document.withdraw(
                new Withdrawal(DRAFTER_ID, 1, WITHDRAWAL_REASON, WITHDRAWN_AT), SESSION_LOGIN_HISTORY_ID);

        assertThat(result.stoppedSteps()).hasSize(3)
                .allSatisfy(step -> assertThat(step.getStatus()).isEqualTo(ApprovalLineStatus.STOPPED));
        assertThat(result.stoppedSteps().getFirst().getStep()).isEqualTo(1);
        assertThat(result.stoppedSteps().getFirst().getArrivedAt()).isEqualTo(SUBMITTED_AT);
        assertThat(result.history()).isEqualTo(new DocumentHistory(DocumentEventType.WITHDRAWN, DRAFTER_ID,
                SESSION_LOGIN_HISTORY_ID, WITHDRAWAL_REASON));
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.DRAFT);
        assertThat(document.getWorkingSavedAt()).isEqualTo(WITHDRAWN_AT);
    }

    @Test
    @DisplayName("사유 없이 회수해도 되고, 그때 이력의 사유는 비어 있다.")
    void drafterWithdrawsWithoutReason() {
        Document document = inProgressDocument(1, noApprovalYet());

        WithdrawalResult result = document.withdraw(
                new Withdrawal(DRAFTER_ID, 1, null, WITHDRAWN_AT), SESSION_LOGIN_HISTORY_ID);

        assertThat(result.history().reason()).isNull();
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.DRAFT);
    }

    @Test
    @DisplayName("지금 차례인 김팀장이 회수를 부르면 기안자가 아니므로 DOCUMENT_NOT_FOUND로 거절하고, 문서는 그대로 결재 중이다.")
    void approverCannotWithdraw() {
        Document document = inProgressDocument(1, noApprovalYet());

        assertThatThrownBy(() -> document.withdraw(
                new Withdrawal(KIM_TEAM_HEAD_ID, 1, null, WITHDRAWN_AT), SESSION_LOGIN_HISTORY_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_FOUND);
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
    }

    @Test
    @DisplayName("관계없는 최사원이 완료된 문서에 회수를 불러도 상태 검사보다 기안자 검사가 먼저라 DOCUMENT_NOT_FOUND다.")
    void unrelatedEmployeeGetsNotFoundBeforeStateCheck() {
        Document document = Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                        7L, DocumentStatus.COMPLETED, 1L, "출장 신청",
                        DRAFTER_ID, "DEPARTMENT", false, null, null, 6, 1, DEPARTMENT_ID, DEPARTMENT_ID, SUBMITTED_AT),
                new ApprovalLineSteps(List.of()));

        assertThatThrownBy(() -> document.withdraw(
                new Withdrawal(CHOI_EMPLOYEE_ID, 1, null, WITHDRAWN_AT), SESSION_LOGIN_HISTORY_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_FOUND);
    }

    @Test
    @DisplayName("기안자가 옛 화면의 회차(1)로 회수를 부르면, 문서가 2회차라 DOCUMENT_RESUBMITTED로 거절한다.")
    void staleRoundIsRejectedAsResubmitted() {
        Document document = inProgressDocument(2, noApprovalYet());

        assertThatThrownBy(() -> document.withdraw(
                new Withdrawal(DRAFTER_ID, 1, null, WITHDRAWN_AT), SESSION_LOGIN_HISTORY_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_RESUBMITTED);
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
    }

    @Test
    @DisplayName("김팀장이 이미 승인한 문서는 회수할 수 없어 APPROVAL_ALREADY_STARTED로 거절하고, 문서는 그대로 결재 중이며 작업본 저장 시각도 비어 있다.")
    void withdrawalAfterApprovalIsRefused() {
        Document document = inProgressDocument(1, new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.APPROVED, SUBMITTED_AT, KIM_TEAM_HEAD_ID),
                ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.CURRENT, APPROVED_AT),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.WAITING, null))));

        assertThatThrownBy(() -> document.withdraw(
                new Withdrawal(DRAFTER_ID, 1, null, WITHDRAWN_AT), SESSION_LOGIN_HISTORY_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.APPROVAL_ALREADY_STARTED);
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
        assertThat(document.getWorkingSavedAt()).isNull();
    }

    @Test
    @DisplayName("이미 회수되어 임시저장이 된 문서를 다시 회수하면 DOCUMENT_NOT_IN_PROGRESS로 거절한다.")
    void withdrawnDocumentCannotBeWithdrawnAgain() {
        Document document = Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                7L, DocumentStatus.DRAFT, 1L, "출장 신청",
                DRAFTER_ID, "DEPARTMENT", false, "{}", WITHDRAWN_AT, 5, 1, DEPARTMENT_ID, DEPARTMENT_ID,
                SUBMITTED_AT), new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.STOPPED, SUBMITTED_AT),
                ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.STOPPED, null),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.STOPPED, null))));

        assertThatThrownBy(() -> document.withdraw(
                new Withdrawal(DRAFTER_ID, 1, null, WITHDRAWN_AT), SESSION_LOGIN_HISTORY_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_IN_PROGRESS);
    }

    @Test
    @DisplayName("반려된 문서는 회수할 수 없어 DOCUMENT_NOT_IN_PROGRESS로 거절한다.")
    void rejectedDocumentCannotBeWithdrawn() {
        Document document = Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                7L, DocumentStatus.REJECTED, 1L, "출장 신청",
                DRAFTER_ID, "DEPARTMENT", false, "{}", APPROVED_AT, 5, 1, DEPARTMENT_ID, DEPARTMENT_ID,
                SUBMITTED_AT), new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.REJECTED, SUBMITTED_AT,
                        KIM_TEAM_HEAD_ID),
                ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.STOPPED, null),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.STOPPED, null))));

        assertThatThrownBy(() -> document.withdraw(
                new Withdrawal(DRAFTER_ID, 1, null, WITHDRAWN_AT), SESSION_LOGIN_HISTORY_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_IN_PROGRESS);
    }

    private ApprovalLineSteps noApprovalYet() {
        return new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.CURRENT, SUBMITTED_AT),
                ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.WAITING, null),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.WAITING, null)));
    }

    private Document inProgressDocument(int submissionRound, ApprovalLineSteps steps) {
        return Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                7L, DocumentStatus.IN_PROGRESS, 1L, "출장 신청",
                DRAFTER_ID, "DEPARTMENT", false, null, null, 4, submissionRound, DEPARTMENT_ID, DEPARTMENT_ID,
                SUBMITTED_AT), steps);
    }
}
