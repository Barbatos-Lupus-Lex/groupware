package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.code.AccessBasisType;
import com.groupware.document.domain.code.ApprovalLineStatus;
import com.groupware.document.domain.code.ApproverType;
import com.groupware.document.domain.code.DocumentStatus;
import com.groupware.document.domain.process.Withdrawal;
import com.groupware.organization.DepartmentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class DocumentViewTest {

    private static final long DRAFTER_ID = 1L;
    private static final long KIM_TEAM_HEAD_ID = 11L;
    private static final long LEE_OFFICE_HEAD_ID = 12L;
    private static final long JUNG_DIVISION_HEAD_ID = 13L;
    private static final long PARK_PROXY_ID = 21L;
    private static final long CHOI_EMPLOYEE_ID = 22L;
    private static final long DEPARTMENT_ID = 10L;
    private static final long SESSION_LOGIN_HISTORY_ID = 101L;
    private static final LocalDateTime SUBMITTED_AT = LocalDateTime.of(2026, 12, 15, 9, 30);
    private static final LocalDateTime FIRST_APPROVED_AT = LocalDateTime.of(2026, 12, 15, 10, 0);
    private static final LocalDateTime VIEWED_AT = LocalDateTime.of(2026, 12, 18, 9, 0);

    private static final ApprovalStep KIM_SEAT = new ApprovalStep(1, "인사팀", DepartmentType.TEAM, "팀장",
            KIM_TEAM_HEAD_ID, KIM_TEAM_HEAD_ID, ApproverType.HEAD);
    private static final ApprovalStep LEE_SEAT = new ApprovalStep(2, "경영지원실", DepartmentType.OFFICE, "실장",
            LEE_OFFICE_HEAD_ID, LEE_OFFICE_HEAD_ID, ApproverType.HEAD);
    private static final ApprovalStep JUNG_SEAT = new ApprovalStep(3, "경영본부", DepartmentType.DIVISION, "본부장",
            JUNG_DIVISION_HEAD_ID, JUNG_DIVISION_HEAD_ID, ApproverType.HEAD);
    private static final ApprovalStep DRAFTER_SEAT = new ApprovalStep(1, "인사팀", DepartmentType.TEAM, null,
            DRAFTER_ID, DRAFTER_ID, ApproverType.DRAFTER);

    @Test
    @DisplayName("기안자 박사원이 열면 근거는 기안자(DRAFTER)이고, 지금 할 수 있는 처리는 없다.")
    void drafterViewsAsDrafter() {
        Document document = inProgressDocument(leeOfficeHeadTurn());

        DocumentViewer viewer = document.checkViewableBy(DRAFTER_ID, List.of());

        assertThat(viewer).isEqualTo(
                new DocumentViewer(AccessBasisType.DRAFTER, ApprovalAvailability.NONE, false, false));
    }

    @Test
    @DisplayName("지금 칸의 이실장이 열면 근거는 결재선(APPROVAL_LINE)이고, 본인 처리(SELF)를 할 수 있다.")
    void currentApproverViewsAndCanProcess() {
        Document document = inProgressDocument(leeOfficeHeadTurn());

        DocumentViewer viewer = document.checkViewableBy(LEE_OFFICE_HEAD_ID, List.of());

        assertThat(viewer).isEqualTo(
                new DocumentViewer(AccessBasisType.APPROVAL_LINE, ApprovalAvailability.SELF, false, false));
    }

    @Test
    @DisplayName("아직 차례가 오지 않은 정본부장이 열면 근거는 결재선이고, 할 수 있는 처리는 없다.")
    void laterApproverViewsWithoutProcess() {
        Document document = inProgressDocument(leeOfficeHeadTurn());

        DocumentViewer viewer = document.checkViewableBy(JUNG_DIVISION_HEAD_ID, List.of());

        assertThat(viewer).isEqualTo(
                new DocumentViewer(AccessBasisType.APPROVAL_LINE, ApprovalAvailability.NONE, false, false));
    }

    @Test
    @DisplayName("이실장의 대결자가 박부장 한 명이면, 박부장이 열 때 근거는 대결(PROXY)이고 대결 처리를 할 수 있다.")
    void singleProxyViewsAndCanProcess() {
        Document document = inProgressDocument(leeOfficeHeadTurn());

        DocumentViewer viewer = document.checkViewableBy(PARK_PROXY_ID, List.of(PARK_PROXY_ID));

        assertThat(viewer).isEqualTo(
                new DocumentViewer(AccessBasisType.PROXY, ApprovalAvailability.PROXY, false, false));
    }

    @Test
    @DisplayName("대결 배정이 박부장과 최대리로 겹쳐 있어도 박부장은 문서를 열 수 있고, 처리는 할 수 없다(PROXY_OVERLAPPED).")
    void overlappedProxyViewsButCannotProcess() {
        Document document = inProgressDocument(leeOfficeHeadTurn());

        DocumentViewer viewer = document.checkViewableBy(PARK_PROXY_ID, List.of(PARK_PROXY_ID, CHOI_EMPLOYEE_ID));

        assertThat(viewer).isEqualTo(
                new DocumentViewer(AccessBasisType.PROXY, ApprovalAvailability.PROXY_OVERLAPPED, false, false));
    }

    @Test
    @DisplayName("2칸을 대결로 처리한 박부장은 대결 배정이 끝나도 열 수 있고, 근거는 결재선이다.")
    void processedProxyViewsAsApprovalLine() {
        Document document = inProgressDocument(new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.APPROVED, SUBMITTED_AT, KIM_TEAM_HEAD_ID),
                ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.APPROVED, SUBMITTED_AT, PARK_PROXY_ID),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.CURRENT, FIRST_APPROVED_AT))));

        DocumentViewer viewer = document.checkViewableBy(PARK_PROXY_ID, List.of());

        assertThat(viewer).isEqualTo(
                new DocumentViewer(AccessBasisType.APPROVAL_LINE, ApprovalAvailability.NONE, false, false));
    }

    @Test
    @DisplayName("기안자가 결재 칸도 맡은 본인 결재 문서는 근거가 기안자이고, 본인 처리를 할 수 있다.")
    void drafterWhoIsAlsoApproverViewsAsDrafter() {
        Document document = inProgressDocument(new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(DRAFTER_SEAT, ApprovalLineStatus.CURRENT, SUBMITTED_AT))));

        DocumentViewer viewer = document.checkViewableBy(DRAFTER_ID, List.of());

        assertThat(viewer).isEqualTo(
                new DocumentViewer(AccessBasisType.DRAFTER, ApprovalAvailability.SELF, true, false));
    }

    @Test
    @DisplayName("결재선과 관계없는 최대리가 열면 DOCUMENT_NOT_FOUND로 거절해 문서가 있는지 알리지 않는다.")
    void unrelatedEmployeeGetsNotFound() {
        Document document = inProgressDocument(leeOfficeHeadTurn());

        assertThatThrownBy(() -> document.checkViewableBy(CHOI_EMPLOYEE_ID, List.of()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_FOUND);
    }

    @Test
    @DisplayName("완료된 문서를 결재선의 이실장이 열면 근거는 결재선이고, 할 수 있는 처리는 없다.")
    void completedDocumentHasNothingToProcess() {
        Document document = Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                        7L, DocumentStatus.COMPLETED, 1L, "출장 신청",
                        DRAFTER_ID, "DEPARTMENT", false, null, null, 6, 1, DEPARTMENT_ID, DEPARTMENT_ID, SUBMITTED_AT),
                new ApprovalLineSteps(List.of(
                        ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.APPROVED, SUBMITTED_AT, KIM_TEAM_HEAD_ID),
                        ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.APPROVED, FIRST_APPROVED_AT,
                                LEE_OFFICE_HEAD_ID),
                        ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.APPROVED, FIRST_APPROVED_AT,
                                JUNG_DIVISION_HEAD_ID))));

        DocumentViewer viewer = document.checkViewableBy(LEE_OFFICE_HEAD_ID, List.of());

        assertThat(viewer).isEqualTo(
                new DocumentViewer(AccessBasisType.APPROVAL_LINE, ApprovalAvailability.NONE, false, false));
    }

    @Test
    @DisplayName("아무도 승인하지 않은 문서를 기안자가 열면 회수할 수 있다(withdrawable)고 받고, 그대로 회수하면 성공한다.")
    void drafterCanWithdrawBeforeAnyApproval() {
        Document document = inProgressDocument(kimTeamHeadTurn());

        DocumentViewer viewer = document.checkViewableBy(DRAFTER_ID, List.of());

        assertThat(viewer).isEqualTo(
                new DocumentViewer(AccessBasisType.DRAFTER, ApprovalAvailability.NONE, true, false));
        assertThat(document.withdraw(new Withdrawal(DRAFTER_ID, 1, null, VIEWED_AT), SESSION_LOGIN_HISTORY_ID)
                .stoppedSteps()).hasSize(3);
    }

    @Test
    @DisplayName("김팀장이 승인한 뒤 기안자가 열면 회수할 수 없다고 받고, 회수를 불러도 APPROVAL_ALREADY_STARTED로 거절된다.")
    void drafterCannotWithdrawAfterApproval() {
        Document document = inProgressDocument(leeOfficeHeadTurn());

        DocumentViewer viewer = document.checkViewableBy(DRAFTER_ID, List.of());

        assertThat(viewer.withdrawable()).isFalse();
        assertThatThrownBy(() -> document.withdraw(new Withdrawal(DRAFTER_ID, 1, null, VIEWED_AT),
                SESSION_LOGIN_HISTORY_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.APPROVAL_ALREADY_STARTED);
    }

    @Test
    @DisplayName("회수되어 임시저장이 된 문서는 기안자만 열 수 있고(회수할 수 없음), 그 회차의 김팀장이 열면 DOCUMENT_NOT_FOUND다.")
    void withdrawnDocumentIsVisibleOnlyToDrafter() {
        Document document = Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                7L, DocumentStatus.DRAFT, 1L, "출장 신청",
                DRAFTER_ID, "DEPARTMENT", false, "본문", VIEWED_AT, 5, 1, DEPARTMENT_ID, DEPARTMENT_ID,
                SUBMITTED_AT), new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.STOPPED, SUBMITTED_AT),
                ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.STOPPED, null),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.STOPPED, null))));

        DocumentViewer viewer = document.checkViewableBy(DRAFTER_ID, List.of());

        assertThat(viewer).isEqualTo(
                new DocumentViewer(AccessBasisType.DRAFTER, ApprovalAvailability.NONE, false, true));
        assertThatThrownBy(() -> document.checkViewableBy(KIM_TEAM_HEAD_ID, List.of()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_FOUND);
    }

    @Test
    @DisplayName("반려된 문서를 기안자가 열면 고칠 수 있다(editable)고 받고, 반려한 김팀장이 열면 고칠 수 없다고 받는다.")
    void onlyDrafterCanEditRejectedDocument() {
        Document document = Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                7L, DocumentStatus.REJECTED, 1L, "출장 신청",
                DRAFTER_ID, "DEPARTMENT", false, "본문", FIRST_APPROVED_AT, 5, 1, DEPARTMENT_ID, DEPARTMENT_ID,
                SUBMITTED_AT), new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.REJECTED, SUBMITTED_AT, KIM_TEAM_HEAD_ID),
                ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.STOPPED, null),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.STOPPED, null))));

        assertThat(document.checkViewableBy(DRAFTER_ID, List.of())).isEqualTo(
                new DocumentViewer(AccessBasisType.DRAFTER, ApprovalAvailability.NONE, false, true));
        assertThat(document.checkViewableBy(KIM_TEAM_HEAD_ID, List.of())).isEqualTo(
                new DocumentViewer(AccessBasisType.APPROVAL_LINE, ApprovalAvailability.NONE, false, false));
    }

    @Test
    @DisplayName("한 번도 올리지 않은 임시저장은 회차가 없어 열람 기록을 남기지 않는다.")
    void draftLeavesNoViewLog() {
        Document document = Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                        7L, DocumentStatus.DRAFT, 1L, "출장 신청",
                        DRAFTER_ID, "DEPARTMENT", false, "본문", SUBMITTED_AT, 0, null, null, null, null),
                new ApprovalLineSteps(List.of()));
        DocumentViewer viewer = document.checkViewableBy(DRAFTER_ID, List.of());

        assertThat(document.recordView(viewer, Optional.empty(), VIEWED_AT)).isEmpty();
    }

    @Test
    @DisplayName("이실장이 처음 열면 1회차, 결재선 근거의 열람 기록을 남긴다.")
    void firstViewLeavesViewLog() {
        Document document = inProgressDocument(leeOfficeHeadTurn());
        DocumentViewer viewer = document.checkViewableBy(LEE_OFFICE_HEAD_ID, List.of());

        assertThat(document.recordView(viewer, Optional.empty(), VIEWED_AT))
                .contains(new DocumentViewLog(1, AccessBasisType.APPROVAL_LINE));
    }

    @Test
    @DisplayName("마지막 열람이 9분 59초 전이면 기록을 남기지 않고, 정확히 10분 전이면 새로 남긴다.")
    void reopenWithinTenMinutesLeavesNoViewLog() {
        Document document = inProgressDocument(leeOfficeHeadTurn());
        DocumentViewer viewer = document.checkViewableBy(LEE_OFFICE_HEAD_ID, List.of());

        assertThat(document.recordView(viewer, Optional.of(VIEWED_AT.minusMinutes(10).plusSeconds(1)), VIEWED_AT))
                .isEmpty();
        assertThat(document.recordView(viewer, Optional.of(VIEWED_AT.minusMinutes(10)), VIEWED_AT))
                .contains(new DocumentViewLog(1, AccessBasisType.APPROVAL_LINE));
    }

    private Document inProgressDocument(ApprovalLineSteps steps) {
        return Document.restoreWithCurrentRoundSteps(new DocumentSnapshot(
                7L, DocumentStatus.IN_PROGRESS, 1L, "출장 신청",
                DRAFTER_ID, "DEPARTMENT", false, null, null, 4, 1, DEPARTMENT_ID, DEPARTMENT_ID,
                SUBMITTED_AT), steps);
    }

    private ApprovalLineSteps kimTeamHeadTurn() {
        return new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.CURRENT, SUBMITTED_AT),
                ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.WAITING, null),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.WAITING, null)));
    }

    private ApprovalLineSteps leeOfficeHeadTurn() {
        return new ApprovalLineSteps(List.of(
                ApprovalLineStep.restore(KIM_SEAT, ApprovalLineStatus.APPROVED, SUBMITTED_AT, KIM_TEAM_HEAD_ID),
                ApprovalLineStep.restore(LEE_SEAT, ApprovalLineStatus.CURRENT, FIRST_APPROVED_AT),
                ApprovalLineStep.restore(JUNG_SEAT, ApprovalLineStatus.WAITING, null)));
    }
}
