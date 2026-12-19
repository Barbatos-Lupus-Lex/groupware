package com.groupware.document.domain;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.code.DocumentStatus;
import com.groupware.document.domain.history.DocumentEventType;
import com.groupware.document.domain.history.DocumentHistory;
import com.groupware.form.ApprovalRule;
import com.groupware.form.CurrentFormVersion;
import com.groupware.form.RuleConditionType;
import com.groupware.organization.ChainDepartment;
import com.groupware.organization.DepartmentType;
import com.groupware.organization.DutyType;
import com.groupware.organization.EmployeeAffiliation;
import com.groupware.organization.SeatHolder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 스프링과 DB없이 Document의 규칙만 검증한다.
 */
public class DocumentTest {

    private static final LocalDateTime SAVED_AT = LocalDateTime.of(2026, 12, 12, 9, 0);
    private static final LocalDateTime EDITED_AT = LocalDateTime.of(2026, 12, 12, 10, 0);
    private static final long DRAFTER_ID = 1L;
    private static final long OTHER_EMPLOYEE_ID = 2L;
    private static final LocalDateTime SUBMITTED_AT = LocalDateTime.of(2026, 12, 15, 9, 30, 0);
    private static final long SESSION_LOGIN_HISTORY_ID = 101L;
    private static final long DRAFTER_DEPARTMENT_ID = 10L;
    private static final CurrentFormVersion LATEST_FORM_VERSION = new CurrentFormVersion(1L, 2L, "ALL");
    private static final ApprovalRule NONE_RULE =
            new ApprovalRule(30L, RuleConditionType.NONE, null, null, DepartmentType.TEAM);
    private static final EmployeeAffiliation DRAFTER_AFFILIATION = new EmployeeAffiliation(
            DRAFTER_ID, "박사원", DRAFTER_DEPARTMENT_ID, "인사팀", DepartmentType.TEAM, null, "사원");

    @Test
    @DisplayName("임시저장 문서를 연 뒤 다른 탭이나 기기에서 바뀐 것이 없으면(문서 version이 같으면), 내가 고쳐 보낸 제목, 본문, 긴급 여부와 고친 시각으로 바뀐다.")
    void editDraftChangesWorkingFields() {
        Document document = documentOf(DocumentStatus.DRAFT, 3);
        document.editDraft("고친 제목", "고친 본문", true, 3, EDITED_AT);

        assertThat(document.getTitle()).isEqualTo("고친 제목");
        assertThat(document.getBody()).isEqualTo("고친 본문");
        assertThat(document.isUrgent()).isTrue();
        assertThat(document.getWorkingSavedAt()).isEqualTo(EDITED_AT);
    }

    @Test
    @DisplayName("상신된 문서를 고치면 DOCUMENT_NOT_DRAFT로 거절하고 값은 그대로다.")
    void submittedDocumentCannotBeEdited() {
        Document document = documentOf(DocumentStatus.IN_PROGRESS, 3);

        assertThatThrownBy(() -> document.editDraft("고친 제목", "고친 본문", true, 3, EDITED_AT))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_DRAFT);
        assertThat(document.getTitle()).isEqualTo("원래 제목");
    }

    @Test
    @DisplayName("임시저장 문서를 연 뒤 다른 탭이나 기기에서 먼저 저장했으면(문서 version이 다르면) DOCUMENT_VERSION_CONFLICT로 거절한다.")
    void staleVersionIsRejected() {
        Document document = documentOf(DocumentStatus.DRAFT, 3);
        assertThatThrownBy(() -> document.editDraft("고친 제목", "고친 본문", true, 2, EDITED_AT))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_VERSION_CONFLICT);
    }

    @Test
    @DisplayName("상신된 문서를 옛 문서 version으로 고치면 이미 상신된 문서라는 이유를 먼저 알린다.")
    void notDraftIsCheckedBeforeVersion() {
        Document document = documentOf(DocumentStatus.IN_PROGRESS, 3);
        assertThatThrownBy(() -> document.editDraft("고친 제목", "고친 본문", true, 2, EDITED_AT))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_DRAFT);

    }

    @Test
    @DisplayName("기안자가 연 뒤 바뀌지 않은 임시저장 문서는 상신할 수 있다.")
    void drafterCanSubmitUnchangedDraft() {
        Document document = documentOf(DocumentStatus.DRAFT, 3);

        assertThatCode(() -> document.checkSubmittableBy(DRAFTER_ID, 3)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("기안자가 아닌 사원이 상신하면 문서가 있는지 알리지 않고 DOCUMENT_NOT_FOUND로 거절한다.")
    void otherEmployeeCannotSubmit() {
        Document document = documentOf(DocumentStatus.DRAFT, 3);

        assertThatThrownBy(() -> document.checkSubmittableBy(OTHER_EMPLOYEE_ID, 3))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_FOUND);
    }

    @Test
    @DisplayName("작업본을 비운 상신된 문서를 다시 상신하면 DOCUMENT_NOT_DRAFT로 거절한다.")
    void submittedDocumentCannotBeSubmittedAgain() {
        Document document = Document.restore(7L, DocumentStatus.IN_PROGRESS, 1L, "원래 제목", DRAFTER_ID,
                "DEPARTMENT", false, null, null, 4, 1, DRAFTER_DEPARTMENT_ID, DRAFTER_DEPARTMENT_ID, SAVED_AT);

        assertThatThrownBy(() -> document.checkSubmittableBy(DRAFTER_ID, 4))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_DRAFT);
    }

    @Test
    @DisplayName("임시저장 문서를 연 뒤 다른 곳에서 먼저 저장했으면 상신도 DOCUMENT_VERSION_CONFLICT로 거절한다.")
    void staleVersionCannotBeSubmitted() {
        Document document = documentOf(DocumentStatus.DRAFT, 3);

        assertThatThrownBy(() -> document.checkSubmittableBy(DRAFTER_ID, 2))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_VERSION_CONFLICT);
    }

    @Test
    @DisplayName("임시저장 문서는 작업본 없이 만들 수 없다.")
    void draftRequiresWorkingContent() {
        assertThatThrownBy(() -> Document.restore(7L, DocumentStatus.DRAFT, 1L, "원래 제목", DRAFTER_ID,
                "DEPARTMENT", false, null, null, 0, null, null, null, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("처음 상신하면 1회차이고, 처리 이력은 기안자가 이 로그인에서 한 상신(SUBMITTED)이다.")
    void firstSubmitIsRoundOneSubmitted() {
        Document document = documentOf(DocumentStatus.DRAFT, 3);

        submit(document, DRAFTER_AFFILIATION);

        assertThat(document.getSubmissionRound()).isEqualTo(1);
        assertThat(document.getNewVersion().submissionRound()).isEqualTo(1);
        assertThat(document.getNewHistory())
                .isEqualTo(new DocumentHistory(DocumentEventType.SUBMITTED, DRAFTER_ID, SESSION_LOGIN_HISTORY_ID));
    }

    @Test
    @DisplayName("상신하면 진행 중이 되고, 본문은 확정본으로 옮겨 가 작업본이 비며, 기안 부서·관리 부서·마지막 상신 시각이 채워진다.")
    void submitMovesDraftToInProgress() {
        Document document = documentOf(DocumentStatus.DRAFT, 3);

        submit(document, DRAFTER_AFFILIATION);

        assertThat(document.getStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
        assertThat(document.getNewVersion().body()).isEqualTo("원래 본문");
        assertThat(document.getBody()).isNull();
        assertThat(document.getWorkingSavedAt()).isNull();
        assertThat(document.getDraftDepartmentId()).isEqualTo(DRAFTER_DEPARTMENT_ID);
        assertThat(document.getManagingDepartmentId()).isEqualTo(DRAFTER_DEPARTMENT_ID);
        assertThat(document.getLastSubmittedAt()).isEqualTo(SUBMITTED_AT);
        assertThat(document.getApprovalLineSteps()).hasSize(1);
    }

    @Test
    @DisplayName("임시저장 뒤 양식이 새 버전이 되었으면, 상신할 때 양식 버전과 공개 범위를 새 버전 것으로 다시 받는다.")
    void submitCopiesLatestFormVersion() {
        Document document = documentOf(DocumentStatus.DRAFT, 3);

        submit(document, DRAFTER_AFFILIATION);

        assertThat(document.getFormVersionId()).isEqualTo(2L);
        assertThat(document.getDisclosureScopeType()).isEqualTo("ALL");
        assertThat(document.getNewVersion().formVersionId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("회수한 뒤 다시 상신하면 2회차지만 재상신이 아닌 상신이고, 기안 부서·관리 부서는 처음 상신 때 값을 지킨다.")
    void submitAfterWithdrawalIsSecondRoundSubmitted() {
        Document document = Document.restore(7L, DocumentStatus.DRAFT, 1L, "원래 제목", DRAFTER_ID, "DEPARTMENT",
                false, "원래 본문", SAVED_AT, 5, 1, DRAFTER_DEPARTMENT_ID, DRAFTER_DEPARTMENT_ID, SAVED_AT);
        EmployeeAffiliation movedAffiliation = new EmployeeAffiliation(
                DRAFTER_ID, "박사원", 20L, "총무팀", DepartmentType.TEAM, null, "사원");

        submit(document, movedAffiliation);

        assertThat(document.getSubmissionRound()).isEqualTo(2);
        assertThat(document.getNewHistory().documentEventType()).isEqualTo(DocumentEventType.SUBMITTED);
        assertThat(document.getDraftDepartmentId()).isEqualTo(DRAFTER_DEPARTMENT_ID);
        assertThat(document.getManagingDepartmentId()).isEqualTo(DRAFTER_DEPARTMENT_ID);
    }

    @Test
    @DisplayName("이미 진행 중인 문서는 상신하지 않고 DOCUMENT_NOT_DRAFT로 거절한다.")
    void inProgressDocumentCannotBeSubmitted() {
        Document document = Document.restore(7L, DocumentStatus.IN_PROGRESS, 1L, "원래 제목", DRAFTER_ID,
                "DEPARTMENT", false, null, null, 4, 1, DRAFTER_DEPARTMENT_ID, DRAFTER_DEPARTMENT_ID, SAVED_AT);

        assertThatThrownBy(() -> submit(document, DRAFTER_AFFILIATION))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_DRAFT);
    }

    private Document documentOf(DocumentStatus status, int version) {
        return Document.restore(7L, status, 1L, "원래 제목", DRAFTER_ID, "DEPARTMENT", false, "원래 본문", SAVED_AT,
                version, null, null, null, null);
    }

    private void submit(Document document, EmployeeAffiliation affiliation) {
        document.submit(LATEST_FORM_VERSION, NONE_RULE, affiliation, approvalLine(),
                SESSION_LOGIN_HISTORY_ID, SUBMITTED_AT);
    }

    private ApprovalLine approvalLine() {
        return new ApprovalLineDepartments(
                List.of(new ChainDepartment(DRAFTER_DEPARTMENT_ID, "인사팀", DepartmentType.TEAM, 0)),
                List.of(new SeatHolder(DRAFTER_DEPARTMENT_ID, DutyType.HEAD, 5L, false)),
                List.of()
        ).createApprovalLine(new ApprovalLineDrafter(DRAFTER_ID, null), DepartmentType.TEAM);
    }
}
