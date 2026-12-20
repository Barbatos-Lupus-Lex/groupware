package com.groupware.document.persistence;

import com.groupware.account.WithRegularAccount;
import com.groupware.common.BusinessException;
import com.groupware.common.CurrentAccountProvider;
import com.groupware.common.ErrorCode;
import com.groupware.document.SavedApprovalLine;
import com.groupware.document.domain.*;
import com.groupware.document.domain.code.AccessBasisType;
import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.code.DocumentStatus;
import com.groupware.document.domain.process.*;
import com.groupware.document.domain.value.ApproverSignature;
import com.groupware.document.domain.value.ContentHash;
import com.groupware.document.domain.value.DocumentNumber;
import com.groupware.form.ApprovalRule;
import com.groupware.form.CurrentFormVersion;
import com.groupware.form.FormQueryService;
import com.groupware.form.RuleConditionType;
import com.groupware.organization.ChainDepartment;
import com.groupware.organization.DepartmentType;
import com.groupware.organization.EmployeeAffiliation;
import com.groupware.organization.OrganizationFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class DocumentRepositoryTest {

    private static final String FORM_CODE = "DRAFT_GENERAL";
    private static final String BODY_WITH_QUOTES = "그는 \"좋다\"고 했다\n둘째 줄";
    private static final String VERSION_CONTENT = "{\"body\":\"그는 \\\"좋다\\\"고 했다\\n둘째 줄\"}";
    private static final String DEPARTMENT_NAME = "인사팀";
    private static final long SESSION_LOGIN_HISTORY_ID = 1L;
    private static final String NUMBER_DEPARTMENT_NAME = "완료저장시험부서";
    private static final String REJECTION_REASON = "예산 근거를 붙여 주세요";
    private static final String WITHDRAWAL_REASON = "첨부 자료를 빠뜨렸습니다";

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private FormQueryService formQueryService;

    @Autowired
    private CurrentAccountProvider currentAccountProvider;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Clock clock;

    @Autowired
    private ApprovalLineMapper approvalLineMapper;

    @Test
    @WithRegularAccount
    @DisplayName("새 임시저장 문서를 저장하면 DRAFT, version 0으로 저장되고 감사 컬럼은 로그인한 계정으로 채워진다.")
    void savesNewDraft() {
        Long formId = jdbcTemplate.queryForObject(
                "SELECT form_id FROM form WHERE form_code = ?", Long.class, FORM_CODE
        );
        CurrentFormVersion formVersion = formQueryService.findCurrentByFormId(formId).orElseThrow();

        Long accountId = currentAccountProvider.currentAccountId();
        Long drafterEmployeeId = jdbcTemplate.queryForObject(
                "SELECT employee_id FROM account WHERE account_id = ?", Long.class, accountId
        );

        Document document = Document.draft(formVersion, drafterEmployeeId, "휴가 신청", BODY_WITH_QUOTES, true, LocalDateTime.now(clock));
        Long documentId = documentRepository.save(document);

        Map<String, Object> saved = jdbcTemplate.queryForMap("""
                SELECT document_status,
                       form_version_id,
                       title,
                       drafter_employee_id,
                       disclosure_scope_type,
                       urgent,
                       working_content->>'$.body' AS body,
                       created_by,
                       updated_by,
                       created_at,
                       version
                FROM   document
                WHERE  document_id = ?
                """, documentId);
        assertThat(documentId).isNotNull();
        assertThat(saved.get("document_status")).isEqualTo("DRAFT");
        assertThat(saved.get("form_version_id")).isEqualTo(formVersion.formVersionId());
        assertThat(saved.get("title")).isEqualTo("휴가 신청");
        assertThat(saved.get("drafter_employee_id")).isEqualTo(drafterEmployeeId);
        assertThat(saved.get("disclosure_scope_type")).isEqualTo(formVersion.disclosureScopeType());
        assertThat(saved.get("urgent")).isEqualTo("Y");
        assertThat(saved.get("body")).isEqualTo(BODY_WITH_QUOTES);
        assertThat(saved.get("created_by")).isEqualTo(accountId);
        assertThat(saved.get("updated_by")).isEqualTo(accountId);
        assertThat(saved.get("created_at")).isNotNull();
        assertThat(saved.get("version")).isEqualTo(0);
    }

    @Test
    @WithRegularAccount
    @DisplayName("문서 번호로 잠가 읽으면 저장한 임시저장 문서가 그대로 나오고, 상신 회차는 비어 있다.")
    void findsSavedDraftById() {
        Long formId = jdbcTemplate.queryForObject(
                "SELECT form_id FROM form WHERE form_code = ?", Long.class, FORM_CODE
        );
        CurrentFormVersion formVersion = formQueryService.findCurrentByFormId(formId).orElseThrow();
        Long drafterEmployeeId = jdbcTemplate.queryForObject(
                "SELECT employee_id FROM account WHERE account_id = ?", Long.class,
                currentAccountProvider.currentAccountId()
        );
        Long documentId = documentRepository.save(
                Document.draft(formVersion, drafterEmployeeId, "휴가 신청", BODY_WITH_QUOTES, true, LocalDateTime.now(clock)));

        Document found = documentRepository.findByIdForUpdate(documentId).orElseThrow();

        assertThat(found.getDocumentId()).isEqualTo(documentId);
        assertThat(found.getStatus()).isEqualTo(DocumentStatus.DRAFT);
        assertThat(found.getTitle()).isEqualTo("휴가 신청");
        assertThat(found.getBody()).isEqualTo(BODY_WITH_QUOTES);
        assertThat(found.getDrafterEmployeeId()).isEqualTo(drafterEmployeeId);
        assertThat(found.getVersion()).isEqualTo(0);
        assertThat(found.getSubmissionRound()).isNull();
    }

    @Test
    @DisplayName("없는 문서 번호로 잠가 읽으면 빈 값을 돌려준다.")
    void returnsEmptyForUnknownDocument() {
        assertThat(documentRepository.findByIdForUpdate(Long.MAX_VALUE)).isEmpty();
    }

    @Test
    @WithRegularAccount
    @DisplayName("상신한 문서의 관리 부서 id를 락 없이 읽어 돌려준다.")
    void findsManagingDepartmentIdOfSubmittedDocument() {
        Document document = singleStepDocument();

        assertThat(documentRepository.findManagingDepartmentId(document.getDocumentId()))
                .contains(document.getManagingDepartmentId());
    }

    @Test
    @WithRegularAccount
    @DisplayName("상신 전 임시저장 문서와 없는 문서의 관리 부서 id는 빈 값을 돌려준다.")
    void returnsEmptyManagingDepartmentIdBeforeSubmission() {
        Long formId = jdbcTemplate.queryForObject(
                "SELECT form_id FROM form WHERE form_code = ?", Long.class, FORM_CODE
        );
        CurrentFormVersion formVersion = formQueryService.findCurrentByFormId(formId).orElseThrow();
        Long drafterEmployeeId = jdbcTemplate.queryForObject(
                "SELECT employee_id FROM account WHERE account_id = ?", Long.class,
                currentAccountProvider.currentAccountId()
        );
        Long draftId = documentRepository.save(
                Document.draft(formVersion, drafterEmployeeId, "휴가 신청", BODY_WITH_QUOTES, true, LocalDateTime.now(clock)));

        assertThat(documentRepository.findManagingDepartmentId(draftId)).isEmpty();
        assertThat(documentRepository.findManagingDepartmentId(Long.MAX_VALUE)).isEmpty();
    }

    @Test
    @WithRegularAccount
    @DisplayName("임시저장 문서를 처음 상신해 저장하면 문서가 IN_PROGRESS, 회차 1이 되고, 기안 부서와 관리 부서가 채워지며, 작업본이 비워지고 version이 1 오른다.")
    void savesSubmittedDocument() {
        Submission submission = submittedDocument();
        Document document = submission.document();

        documentRepository.saveSubmission(document, submission.result());

        SavedDocument saved = SavedDocument.findById(jdbcTemplate, document.getDocumentId());
        assertThat(saved.documentStatus()).isEqualTo("IN_PROGRESS");
        assertThat(saved.submissionRound()).isEqualTo(1);
        assertThat(saved.draftDepartmentId()).isEqualTo(document.getDraftDepartmentId());
        assertThat(saved.managingDepartmentId()).isEqualTo(document.getDraftDepartmentId());
        assertThat(saved.lastSubmittedAt()).isEqualTo(document.getLastSubmittedAt());
        assertThat(saved.workingContent()).isNull();
        assertThat(saved.workingSavedAt()).isNull();
        assertThat(saved.version()).isEqualTo(1);
    }

    @Test
    @WithRegularAccount
    @DisplayName("상신하면 확정본의 내용 해시와 상신 이력의 내용 해시가 같고, 저장된 확정본 글자로 다시 계산해도 같은 값이 나온다.")
    void versionAndHistoryShareContentHash() {
        Submission submission = submittedDocument();
        Document document = submission.document();

        documentRepository.saveSubmission(document, submission.result());

        SavedDocumentVersion version = SavedDocumentVersion.findByDocumentAndRound(jdbcTemplate, document.getDocumentId(), 1);
        SavedDocumentHistory history = SavedDocumentHistory.findByDocumentAndRound(jdbcTemplate, document.getDocumentId(), 1);
        String recalculated = ContentHash.of(version.content(), version.formVersionId(), version.rendererVersion()).value();
        assertThat(history.contentHash()).isEqualTo(version.contentHash());
        assertThat(recalculated).isEqualTo(version.contentHash());
        assertThat(history.documentEventType()).isEqualTo("SUBMITTED");
        assertThat(history.businessActorEmployeeId()).isEqualTo(document.getDrafterEmployeeId());
        assertThat(history.sessionLoginHistoryId()).isEqualTo(SESSION_LOGIN_HISTORY_ID);
    }

    @Test
    @WithRegularAccount
    @DisplayName("상신하면 확정본에 작업본과 같은 {\"body\": 본문} 모양의 글자, 렌더러 버전 R1, 상신 때의 기안자 서명이 남는다.")
    void storesVersionContentAndRendererVersion() {
        Submission submission = submittedDocument();
        Document document = submission.document();

        documentRepository.saveSubmission(document, submission.result());

        SavedDocumentVersion version = SavedDocumentVersion.findByDocumentAndRound(jdbcTemplate, document.getDocumentId(), 1);
        assertThat(version.content()).isEqualTo(VERSION_CONTENT);
        assertThat(version.rendererVersion()).isEqualTo("R1");
        assertThat(version.approvalRuleId()).isEqualTo(submission.result().newVersion().approvalRuleId());
        assertThat(version.drafterName()).isEqualTo("박사원");
        assertThat(version.drafterDepartmentName()).isEqualTo(DEPARTMENT_NAME);
        assertThat(version.drafterGradeName()).isEqualTo("사원");
        assertThat(version.drafterDutyName()).isNull();
        assertThat(version.createdBy()).isEqualTo(currentAccountProvider.currentAccountId());
    }

    @Test
    @WithRegularAccount
    @DisplayName("부서장이 없는 부서의 사원이 상신하면 본인 결재 칸 하나가 CURRENT로, 상신 시각을 도착 시각으로 저장된다.")
    void savesFirstApprovalLineAsCurrent() {
        Submission submission = submittedDocument();
        Document document = submission.document();

        documentRepository.saveSubmission(document, submission.result());

        List<SavedApprovalLine> lines = SavedApprovalLine.findAllByDocument(jdbcTemplate, document.getDocumentId(), 1);
        Long accountId = currentAccountProvider.currentAccountId();
        assertThat(lines).hasSize(1);
        SavedApprovalLine line = lines.getFirst();
        assertThat(line.step()).isEqualTo(1);
        assertThat(line.stepDepartmentName()).isEqualTo(DEPARTMENT_NAME);
        assertThat(line.stepDepartmentType()).isEqualTo("TEAM");
        assertThat(line.approvalLineStatus()).isEqualTo("CURRENT");
        assertThat(line.originalApproverEmployeeId()).isEqualTo(document.getDrafterEmployeeId());
        assertThat(line.approverEmployeeId()).isEqualTo(document.getDrafterEmployeeId());
        assertThat(line.approverType()).isEqualTo("DRAFTER");
        assertThat(line.arrivedAt()).isEqualTo(document.getLastSubmittedAt());
        assertThat(line.createdBy()).isEqualTo(accountId);
        assertThat(line.updatedBy()).isEqualTo(accountId);
    }

    @Test
    @WithRegularAccount
    @DisplayName("상신하는 사이에 다른 곳에서 먼저 저장해 문서 version이 바뀌었으면 DOCUMENT_VERSION_CONFLICT로 거절한다.")
    void rejectsSubmissionWhenVersionChanged() {
        Submission submission = submittedDocument();
        Document document = submission.document();
        jdbcTemplate.update("UPDATE document SET version = version + 1 WHERE document_id = ?", document.getDocumentId());

        assertThatThrownBy(() -> documentRepository.saveSubmission(document, submission.result()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_VERSION_CONFLICT);
    }

    @Test
    @WithRegularAccount
    @DisplayName("승인용으로 잠가 읽으면 기안 부서와 관리 부서를 제자리에 읽고, 이번 회차의 지금 칸 결재자를 안다.")
    void findsDocumentForApproval() {
        Document submitted = documentWithTwoSteps();
        OrganizationFixture fixture = OrganizationFixture.prepare(jdbcTemplate,
                currentAccountProvider.currentAccountId(), clock, LocalDate.of(2030, 1, 1), LocalDate.of(2030, 1, 15));
        long managingDepartmentId = fixture.department("관리부서", DepartmentType.TEAM, fixture.companyId()).id();
        jdbcTemplate.update("UPDATE document SET managing_department_id = ? WHERE document_id = ?",
                managingDepartmentId, submitted.getDocumentId());

        Document found = documentRepository.findWithCurrentRoundForUpdate(submitted.getDocumentId()).orElseThrow();

        assertThat(found.getDraftDepartmentId()).isEqualTo(submitted.getDraftDepartmentId());
        assertThat(found.getManagingDepartmentId()).isEqualTo(managingDepartmentId);
        assertThat(found.getSubmissionRound()).isEqualTo(1);
        assertThat(found.currentApproverEmployeeId()).isEqualTo(Optional.of(submitted.getDrafterEmployeeId()));
    }

    @Test
    @WithRegularAccount
    @DisplayName("승인을 저장하면 지금 칸은 처리 정보와 서명이 채워진 APPROVED, 다음 칸은 도착 시각이 채워진 CURRENT가 되고, 칸 차례가 있고 지문이 없는 승인 이력이 남는다.")
    void savesApproval() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(documentWithTwoSteps().getDocumentId())
                .orElseThrow();
        long drafterEmployeeId = document.getDrafterEmployeeId();
        LocalDateTime approvedAt = LocalDateTime.now(clock);
        ApprovalResult result = approve(document, approvedAt);

        documentRepository.saveApproval(document, result);

        Map<String, Object> approved = jdbcTemplate.queryForMap("""
                SELECT approval_line_status, actual_approver_employee_id, approval_process_type, opinion,
                       signer_name, signer_department_name, signer_grade_name, signer_duty_name
                FROM   approval_line
                WHERE  document_id = ? AND submission_round = 1 AND step = 1
                """, document.getDocumentId());
        assertThat(approved.get("approval_line_status")).isEqualTo("APPROVED");
        assertThat(approved.get("actual_approver_employee_id")).isEqualTo(drafterEmployeeId);
        assertThat(approved.get("approval_process_type")).isEqualTo("SELF");
        assertThat(approved.get("opinion")).isEqualTo("확인했습니다");
        assertThat(approved.get("signer_name")).isEqualTo("박사원");
        assertThat(approved.get("signer_department_name")).isEqualTo(DEPARTMENT_NAME);
        assertThat(approved.get("signer_grade_name")).isEqualTo("사원");
        assertThat(approved.get("signer_duty_name")).isNull();
        assertThat(lineTime("processed_at", document.getDocumentId(), 1)).isEqualTo(approvedAt);

        assertThat(jdbcTemplate.queryForObject("""
                SELECT approval_line_status FROM approval_line
                WHERE  document_id = ? AND submission_round = 1 AND step = 2
                """, String.class, document.getDocumentId())).isEqualTo("CURRENT");
        assertThat(lineTime("arrived_at", document.getDocumentId(), 2)).isEqualTo(approvedAt);

        Map<String, Object> history = jdbcTemplate.queryForMap("""
                SELECT step, business_actor_employee_id, session_login_history_id, content_hash
                FROM   document_history
                WHERE  document_id = ? AND submission_round = 1 AND document_event_type = 'APPROVED'
                """, document.getDocumentId());
        assertThat(history.get("step")).isEqualTo(1);
        assertThat(history.get("business_actor_employee_id")).isEqualTo(drafterEmployeeId);
        assertThat(history.get("session_login_history_id")).isEqualTo(SESSION_LOGIN_HISTORY_ID);
        assertThat(history.get("content_hash")).isNull();
    }

    @Test
    @WithRegularAccount
    @DisplayName("이미 처리된 칸의 승인을 다시 저장하면 NOT_APPROVAL_TURN으로 거절한다.")
    void rejectsApprovalOfProcessedStep() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(documentWithTwoSteps().getDocumentId())
                .orElseThrow();
        ApprovalResult result = approve(document, LocalDateTime.now(clock));
        documentRepository.saveApproval(document, result);

        assertThatThrownBy(() -> documentRepository.saveApproval(document, result))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.NOT_APPROVAL_TURN);
    }

    @Test
    @WithRegularAccount
    @DisplayName("승인을 저장한 뒤 결재 칸을 읽으면 처리한 칸에는 실제 처리자가, 다음 칸에는 빈 값이 들어 있다.")
    void readsActualApproverOfProcessedStep() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(documentWithTwoSteps().getDocumentId())
                .orElseThrow();
        documentRepository.saveApproval(document, approve(document, LocalDateTime.now(clock)));

        List<ApprovalLineRow> rows = approvalLineMapper.findByRound(document.getDocumentId(), 1);

        assertThat(rows.get(0).actualApproverEmployeeId()).isEqualTo(document.getDrafterEmployeeId());
        assertThat(rows.get(1).actualApproverEmployeeId()).isNull();
    }

    @Test
    @WithRegularAccount
    @DisplayName("마지막 칸의 승인을 저장하면 그 칸이 처리 정보와 서명이 채워진 APPROVED가 되고, 완료 이력은 아직 남지 않는다.")
    void savesApprovedLastStep() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(singleStepDocument().getDocumentId())
                .orElseThrow();
        LocalDateTime approvedAt = LocalDateTime.now(clock);
        FinalApproval finalApproval = approveLastStep(document, approvedAt);

        documentRepository.saveApprovedStep(document, finalApproval.approvedStep());

        Map<String, Object> approved = jdbcTemplate.queryForMap("""
                SELECT approval_line_status, actual_approver_employee_id, approval_process_type, signer_name
                FROM   approval_line
                WHERE  document_id = ? AND submission_round = 1 AND step = 1
                """, document.getDocumentId());
        assertThat(approved.get("approval_line_status")).isEqualTo("APPROVED");
        assertThat(approved.get("actual_approver_employee_id")).isEqualTo(document.getDrafterEmployeeId());
        assertThat(approved.get("approval_process_type")).isEqualTo("SELF");
        assertThat(approved.get("signer_name")).isEqualTo("박사원");
        assertThat(lineTime("processed_at", document.getDocumentId(), 1)).isEqualTo(approvedAt);
        assertThat(finalApprovedHistoryCount(document.getDocumentId())).isZero();
    }

    @Test
    @WithRegularAccount
    @DisplayName("완료를 저장하면 문서가 COMPLETED가 되고, 문서 번호와 완료 시각이 채워지며, version이 1 오른다.")
    void savesCompletedDocument() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(singleStepDocument().getDocumentId())
                .orElseThrow();
        LocalDateTime approvedAt = LocalDateTime.now(clock);
        FinalApproval finalApproval = completeWithApprovedStep(document, approvedAt);

        documentRepository.saveCompletion(document, finalApproval);

        Map<String, Object> saved = jdbcTemplate.queryForMap("""
                SELECT document_status, document_no, version
                FROM   document
                WHERE  document_id = ?
                """, document.getDocumentId());
        assertThat(saved.get("document_status")).isEqualTo("COMPLETED");
        assertThat(saved.get("document_no")).isEqualTo(NUMBER_DEPARTMENT_NAME + "-" + approvedAt.getYear() + "-0001");
        assertThat(saved.get("version")).isEqualTo(document.getVersion() + 1);
        assertThat(jdbcTemplate.queryForObject("SELECT completed_at FROM document WHERE document_id = ?",
                LocalDateTime.class, document.getDocumentId())).isEqualTo(approvedAt);
    }

    @Test
    @WithRegularAccount
    @DisplayName("완료를 저장하면 마지막 칸 차례와 이번 회차 확정본의 지문을 가진 FINAL_APPROVED 이력이 남는다.")
    void savesFinalApprovedHistoryWithVersionHash() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(singleStepDocument().getDocumentId())
                .orElseThrow();
        FinalApproval finalApproval = completeWithApprovedStep(document, LocalDateTime.now(clock));

        documentRepository.saveCompletion(document, finalApproval);

        SavedDocumentVersion version = SavedDocumentVersion.findByDocumentAndRound(jdbcTemplate, document.getDocumentId(), 1);
        Map<String, Object> history = jdbcTemplate.queryForMap("""
                SELECT step, business_actor_employee_id, session_login_history_id, content_hash
                FROM   document_history
                WHERE  document_id = ? AND submission_round = 1 AND document_event_type = 'FINAL_APPROVED'
                """, document.getDocumentId());
        assertThat(history.get("step")).isEqualTo(1);
        assertThat(history.get("business_actor_employee_id")).isEqualTo(document.getDrafterEmployeeId());
        assertThat(history.get("session_login_history_id")).isEqualTo(SESSION_LOGIN_HISTORY_ID);
        assertThat(history.get("content_hash")).isEqualTo(version.contentHash());
    }

    @Test
    @WithRegularAccount
    @DisplayName("완료하지 않은 문서를 완료로 저장하려 하면 IllegalStateException이 나고, 문서 상태와 이력은 그대로다.")
    void rejectsCompletionOfIncompleteDocument() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(singleStepDocument().getDocumentId())
                .orElseThrow();
        FinalApproval finalApproval = approveLastStep(document, LocalDateTime.now(clock));

        assertThatThrownBy(() -> documentRepository.saveCompletion(document, finalApproval))
                .isInstanceOf(IllegalStateException.class);
        assertThat(SavedDocument.findById(jdbcTemplate, document.getDocumentId()).documentStatus())
                .isEqualTo("IN_PROGRESS");
        assertThat(finalApprovedHistoryCount(document.getDocumentId())).isZero();
    }

    @Test
    @WithRegularAccount
    @DisplayName("반려를 저장하면 지금 칸은 사유와 서명이 채워진 REJECTED, 기다리던 칸은 처리 정보 없는 STOPPED가 되고, 칸 차례가 있고 지문이 없는 반려 이력이 남는다.")
    void savesRejectedAndStoppedSteps() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(documentWithTwoSteps().getDocumentId())
                .orElseThrow();
        long drafterEmployeeId = document.getDrafterEmployeeId();
        LocalDateTime rejectedAt = LocalDateTime.now(clock);
        RejectionResult result = reject(document, rejectedAt);

        documentRepository.saveRejection(document, result);

        Map<String, Object> rejected = jdbcTemplate.queryForMap("""
                SELECT approval_line_status, actual_approver_employee_id, approval_process_type, opinion, signer_name
                FROM   approval_line
                WHERE  document_id = ? AND submission_round = 1 AND step = 1
                """, document.getDocumentId());
        assertThat(rejected.get("approval_line_status")).isEqualTo("REJECTED");
        assertThat(rejected.get("actual_approver_employee_id")).isEqualTo(drafterEmployeeId);
        assertThat(rejected.get("approval_process_type")).isEqualTo("SELF");
        assertThat(rejected.get("opinion")).isEqualTo(REJECTION_REASON);
        assertThat(rejected.get("signer_name")).isEqualTo("박사원");
        assertThat(lineTime("processed_at", document.getDocumentId(), 1)).isEqualTo(rejectedAt);

        Map<String, Object> stopped = jdbcTemplate.queryForMap("""
                SELECT approval_line_status, actual_approver_employee_id, opinion, arrived_at, processed_at
                FROM   approval_line
                WHERE  document_id = ? AND submission_round = 1 AND step = 2
                """, document.getDocumentId());
        assertThat(stopped.get("approval_line_status")).isEqualTo("STOPPED");
        assertThat(stopped.get("actual_approver_employee_id")).isNull();
        assertThat(stopped.get("opinion")).isNull();
        assertThat(stopped.get("arrived_at")).isNull();
        assertThat(stopped.get("processed_at")).isNull();

        Map<String, Object> history = jdbcTemplate.queryForMap("""
                SELECT step, business_actor_employee_id, session_login_history_id, content_hash
                FROM   document_history
                WHERE  document_id = ? AND submission_round = 1 AND document_event_type = 'REJECTED'
                """, document.getDocumentId());
        assertThat(history.get("step")).isEqualTo(1);
        assertThat(history.get("business_actor_employee_id")).isEqualTo(drafterEmployeeId);
        assertThat(history.get("session_login_history_id")).isEqualTo(SESSION_LOGIN_HISTORY_ID);
        assertThat(history.get("content_hash")).isNull();
    }

    @Test
    @WithRegularAccount
    @DisplayName("반려를 저장하면 문서는 REJECTED가 되고, 이번 회차 확정본의 본문이 작업본으로 복사되며, 작업본 저장 시각은 반려 시각이고 version이 1 오른다.")
    void savesRejectedDocumentWithCopiedWorkingContent() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(documentWithTwoSteps().getDocumentId())
                .orElseThrow();
        LocalDateTime rejectedAt = LocalDateTime.now(clock);
        RejectionResult result = reject(document, rejectedAt);

        documentRepository.saveRejection(document, result);

        SavedDocument saved = SavedDocument.findById(jdbcTemplate, document.getDocumentId());
        SavedDocumentVersion version = SavedDocumentVersion.findByDocumentAndRound(jdbcTemplate,
                document.getDocumentId(), 1);
        assertThat(saved.documentStatus()).isEqualTo("REJECTED");
        assertThat(saved.workingContent()).isEqualTo(version.content());
        assertThat(saved.workingSavedAt()).isEqualTo(rejectedAt);
        assertThat(saved.version()).isEqualTo(document.getVersion() + 1);
        assertThat(documentRepository.findByIdForUpdate(document.getDocumentId()).orElseThrow().getBody())
                .isEqualTo(BODY_WITH_QUOTES);
    }

    @Test
    @WithRegularAccount
    @DisplayName("반려를 저장하는 사이에 문서 version이 바뀌었으면 DOCUMENT_VERSION_CONFLICT로 거절한다.")
    void rejectsRejectionWhenVersionChanged() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(documentWithTwoSteps().getDocumentId())
                .orElseThrow();
        RejectionResult result = reject(document, LocalDateTime.now(clock));
        jdbcTemplate.update("UPDATE document SET version = version + 1 WHERE document_id = ?", document.getDocumentId());

        assertThatThrownBy(() -> documentRepository.saveRejection(document, result))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_VERSION_CONFLICT);
    }

    @Test
    @WithRegularAccount
    @DisplayName("반려하지 않은 문서를 반려로 저장하려 하면 IllegalStateException이 나고, 문서 상태와 이력은 그대로다.")
    void rejectsSavingDocumentThatIsNotRejected() {
        Document rejectedDocument = documentRepository.findWithCurrentRoundForUpdate(
                documentWithTwoSteps().getDocumentId()).orElseThrow();
        RejectionResult result = reject(rejectedDocument, LocalDateTime.now(clock));
        Document inProgressDocument = documentRepository.findWithCurrentRoundForUpdate(
                documentWithTwoSteps().getDocumentId()).orElseThrow();

        assertThatThrownBy(() -> documentRepository.saveRejection(inProgressDocument, result))
                .isInstanceOf(IllegalStateException.class);
        assertThat(SavedDocument.findById(jdbcTemplate, inProgressDocument.getDocumentId()).documentStatus())
                .isEqualTo("IN_PROGRESS");
        assertThat(rejectedHistoryCount(inProgressDocument.getDocumentId())).isZero();
    }

    @Test
    @WithRegularAccount
    @DisplayName("반려된 문서의 작업본을 고쳐 저장하면 상태는 REJECTED 그대로이고, 고친 본문과 저장 시각이 남으며 version이 1 오른다.")
    void savesEditedRejectedDocument() {
        Document rejected = rejectedDocument();
        LocalDateTime editedAt = LocalDateTime.now(clock);
        rejected.editDraft("고친 제목", "고친 본문", false, rejected.getVersion(), editedAt);

        int newVersion = documentRepository.updateDraft(rejected);

        SavedDocument saved = SavedDocument.findById(jdbcTemplate, rejected.getDocumentId());
        assertThat(saved.documentStatus()).isEqualTo("REJECTED");
        assertThat(saved.workingSavedAt()).isEqualTo(editedAt);
        assertThat(newVersion).isEqualTo(rejected.getVersion() + 1);
        assertThat(saved.version()).isEqualTo(newVersion);
        assertThat(documentRepository.findByIdForUpdate(rejected.getDocumentId()).orElseThrow().getBody())
                .isEqualTo("고친 본문");
    }

    @Test
    @WithRegularAccount
    @DisplayName("반려된 문서를 재상신해 저장하면 2회차 확정본과 지문이 같은 RESUBMITTED 이력이 남고, 2회차 결재 칸은 1번부터 CURRENT로 시작하며, 1회차의 반려 칸과 사유는 그대로 남는다.")
    void savesResubmittedDocumentAsNextRound() {
        Document rejected = rejectedDocument();
        int versionBeforeResubmission = rejected.getVersion();
        SubmissionResult result = resubmit(rejected);

        documentRepository.saveSubmission(rejected, result);

        long documentId = rejected.getDocumentId();
        SavedDocument saved = SavedDocument.findById(jdbcTemplate, documentId);
        assertThat(saved.documentStatus()).isEqualTo("IN_PROGRESS");
        assertThat(saved.submissionRound()).isEqualTo(2);
        assertThat(saved.workingContent()).isNull();
        assertThat(saved.version()).isEqualTo(versionBeforeResubmission + 1);

        SavedDocumentVersion secondVersion = SavedDocumentVersion.findByDocumentAndRound(jdbcTemplate, documentId, 2);
        SavedDocumentHistory secondHistory = SavedDocumentHistory.findByDocumentAndRound(jdbcTemplate, documentId, 2);
        assertThat(secondHistory.documentEventType()).isEqualTo("RESUBMITTED");
        assertThat(secondHistory.contentHash()).isEqualTo(secondVersion.contentHash());

        List<SavedApprovalLine> secondLines = SavedApprovalLine.findAllByDocument(jdbcTemplate, documentId, 2);
        assertThat(secondLines).extracting(line -> line.step()).containsExactly(1);
        assertThat(secondLines.getFirst().approvalLineStatus()).isEqualTo("CURRENT");

        List<SavedApprovalLine> firstLines = SavedApprovalLine.findAllByDocument(jdbcTemplate, documentId, 1);
        assertThat(firstLines).extracting(line -> line.approvalLineStatus()).containsExactly("REJECTED", "STOPPED");
        assertThat(firstRoundOpinion(documentId)).isEqualTo(REJECTION_REASON);
    }

    @Test
    @WithRegularAccount
    @DisplayName("회수를 저장하면 차례 칸과 기다리던 칸이 모두 STOPPED가 되고(도착 시각은 그대로), 칸 차례와 지문이 없고 사유가 있는 회수 이력이 남는다.")
    void savesWithdrawnSteps() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(documentWithTwoSteps().getDocumentId())
                .orElseThrow();
        long drafterEmployeeId = document.getDrafterEmployeeId();
        LocalDateTime arrivedAt = lineTime("arrived_at", document.getDocumentId(), 1);
        WithdrawalResult result = withdraw(document, WITHDRAWAL_REASON, LocalDateTime.now(clock));

        documentRepository.saveWithdrawal(document, result);

        List<String> statuses = jdbcTemplate.queryForList("""
                SELECT approval_line_status FROM approval_line
                WHERE  document_id = ? AND submission_round = 1
                ORDER BY step
                """, String.class, document.getDocumentId());
        assertThat(statuses).containsExactly("STOPPED", "STOPPED");
        assertThat(lineTime("arrived_at", document.getDocumentId(), 1)).isEqualTo(arrivedAt);

        Map<String, Object> history = jdbcTemplate.queryForMap("""
                SELECT step, reason, business_actor_employee_id, session_login_history_id, content_hash
                FROM   document_history
                WHERE  document_id = ? AND submission_round = 1 AND document_event_type = 'WITHDRAWN'
                """, document.getDocumentId());
        assertThat(history.get("step")).isNull();
        assertThat(history.get("reason")).isEqualTo(WITHDRAWAL_REASON);
        assertThat(history.get("business_actor_employee_id")).isEqualTo(drafterEmployeeId);
        assertThat(history.get("session_login_history_id")).isEqualTo(SESSION_LOGIN_HISTORY_ID);
        assertThat(history.get("content_hash")).isNull();
    }

    @Test
    @WithRegularAccount
    @DisplayName("회수를 저장하면 문서는 DRAFT가 되고, 이번 회차 확정본의 본문이 작업본으로 복사되며, 작업본 저장 시각은 회수 시각이고 version이 1 오르며, 다시 읽으면 회차가 남은 임시저장으로 되살아난다.")
    void savesWithdrawnDocumentWithCopiedWorkingContent() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(documentWithTwoSteps().getDocumentId())
                .orElseThrow();
        LocalDateTime withdrawnAt = LocalDateTime.now(clock);
        WithdrawalResult result = withdraw(document, WITHDRAWAL_REASON, withdrawnAt);

        documentRepository.saveWithdrawal(document, result);

        SavedDocument saved = SavedDocument.findById(jdbcTemplate, document.getDocumentId());
        SavedDocumentVersion version = SavedDocumentVersion.findByDocumentAndRound(jdbcTemplate,
                document.getDocumentId(), 1);
        assertThat(saved.documentStatus()).isEqualTo("DRAFT");
        assertThat(saved.workingContent()).isEqualTo(version.content());
        assertThat(saved.workingSavedAt()).isEqualTo(withdrawnAt);
        assertThat(saved.version()).isEqualTo(document.getVersion() + 1);
        Document reloaded = documentRepository.findByIdForUpdate(document.getDocumentId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(DocumentStatus.DRAFT);
        assertThat(reloaded.getSubmissionRound()).isEqualTo(1);
        assertThat(reloaded.getBody()).isEqualTo(BODY_WITH_QUOTES);
    }

    @Test
    @WithRegularAccount
    @DisplayName("사유 없이 회수를 저장하면 회수 이력의 사유는 NULL이다.")
    void savesWithdrawalWithoutReason() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(documentWithTwoSteps().getDocumentId())
                .orElseThrow();
        WithdrawalResult result = withdraw(document, null, LocalDateTime.now(clock));

        documentRepository.saveWithdrawal(document, result);

        String reason = jdbcTemplate.queryForObject("""
                SELECT reason FROM document_history
                WHERE  document_id = ? AND submission_round = 1 AND document_event_type = 'WITHDRAWN'
                """, String.class, document.getDocumentId());
        assertThat(reason).isNull();
    }

    @Test
    @WithRegularAccount
    @DisplayName("회수를 저장하는 사이에 문서 version이 바뀌었으면 DOCUMENT_VERSION_CONFLICT로 거절한다.")
    void rejectsWithdrawalWhenVersionChanged() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(documentWithTwoSteps().getDocumentId())
                .orElseThrow();
        WithdrawalResult result = withdraw(document, null, LocalDateTime.now(clock));
        jdbcTemplate.update("UPDATE document SET version = version + 1 WHERE document_id = ?", document.getDocumentId());

        assertThatThrownBy(() -> documentRepository.saveWithdrawal(document, result))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_VERSION_CONFLICT);
    }

    @Test
    @WithRegularAccount
    @DisplayName("회수하지 않은 문서를 회수로 저장하려 하면 IllegalStateException이 나고, 문서 상태와 이력은 그대로다.")
    void rejectsSavingDocumentThatIsNotWithdrawn() {
        Document withdrawnDocument = documentRepository.findWithCurrentRoundForUpdate(
                documentWithTwoSteps().getDocumentId()).orElseThrow();
        WithdrawalResult result = withdraw(withdrawnDocument, null, LocalDateTime.now(clock));
        Document inProgressDocument = documentRepository.findWithCurrentRoundForUpdate(
                documentWithTwoSteps().getDocumentId()).orElseThrow();

        assertThatThrownBy(() -> documentRepository.saveWithdrawal(inProgressDocument, result))
                .isInstanceOf(IllegalStateException.class);
        assertThat(SavedDocument.findById(jdbcTemplate, inProgressDocument.getDocumentId()).documentStatus())
                .isEqualTo("IN_PROGRESS");
        assertThat(withdrawnHistoryCount(inProgressDocument.getDocumentId())).isZero();
    }

    @Test
    @WithRegularAccount
    @DisplayName("문서 보기용으로 읽으면 승인용과 같은 문서와 이번 회차의 지금 칸 결재자를 알고, 없는 문서는 빈 값이다.")
    void findsDocumentForView() {
        Document submitted = documentWithTwoSteps();

        Document found = documentRepository.findWithCurrentRound(submitted.getDocumentId()).orElseThrow();

        assertThat(found.getStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
        assertThat(found.getSubmissionRound()).isEqualTo(1);
        assertThat(found.currentApproverEmployeeId()).isEqualTo(Optional.of(submitted.getDrafterEmployeeId()));
        assertThat(documentRepository.findWithCurrentRound(Long.MAX_VALUE)).isEmpty();
    }

    @Test
    @WithRegularAccount
    @DisplayName("열람 기록을 저장하면 일반 경로(NORMAL)의 열람(VIEW)으로 근거와 회차가 남고, 기록한 계정은 로그인한 계정이다.")
    void savesViewLog() {
        Document document = singleStepDocument();

        documentRepository.saveViewLog(document, new DocumentViewLog(1, AccessBasisType.DRAFTER));

        Map<String, Object> saved = jdbcTemplate.queryForMap("""
                SELECT submission_round, view_route_type, view_action_type, access_basis_type,
                       role_activation_id, created_by
                FROM   document_view_log
                WHERE  document_id = ?
                """, document.getDocumentId());
        assertThat(saved.get("submission_round")).isEqualTo(1);
        assertThat(saved.get("view_route_type")).isEqualTo("NORMAL");
        assertThat(saved.get("view_action_type")).isEqualTo("VIEW");
        assertThat(saved.get("access_basis_type")).isEqualTo("DRAFTER");
        assertThat(saved.get("role_activation_id")).isNull();
        assertThat(saved.get("created_by")).isEqualTo(currentAccountProvider.currentAccountId());
    }

    @Test
    @WithRegularAccount
    @DisplayName("마지막 열람 시각은 같은 계정·문서·회차 기록 중 가장 최근 것이고, 다른 계정의 더 늦은 기록은 보지 않으며, 기록이 없거나 다른 회차로 물으면 빈 값이다.")
    void findsLastViewedAtOfSameRound() {
        Document document = singleStepDocument();
        long accountId = currentAccountProvider.currentAccountId();
        long otherAccountId = Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT MIN(account_id) FROM account WHERE account_id <> ?", Long.class, accountId));
        LocalDateTime earlier = LocalDateTime.of(2026, 12, 18, 9, 0);
        LocalDateTime later = LocalDateTime.of(2026, 12, 18, 9, 5);
        LocalDateTime otherAccountLatest = LocalDateTime.of(2026, 12, 18, 9, 10);
        insertViewLog(document.getDocumentId(), earlier, accountId);
        insertViewLog(document.getDocumentId(), later, accountId);
        insertViewLog(document.getDocumentId(), otherAccountLatest, otherAccountId);

        assertThat(documentRepository.findLastViewedAt(document.getDocumentId(), 1, accountId)).contains(later);
        assertThat(documentRepository.findLastViewedAt(document.getDocumentId(), 2, accountId)).isEmpty();
        assertThat(documentRepository.findLastViewedAt(document.getDocumentId(), null, accountId)).isEmpty();
    }

    private Document singleStepDocument() {
        Submission submission = submittedDocument();
        Document document = submission.document();
        documentRepository.saveSubmission(document, submission.result());
        return document;
    }

    private Document documentWithTwoSteps() {
        Submission submission = submittedDocument();
        Document document = submission.document();
        documentRepository.saveSubmission(document, submission.result());
        LocalDateTime now = LocalDateTime.now(clock);
        Long accountId = currentAccountProvider.currentAccountId();
        jdbcTemplate.update("""
                INSERT INTO approval_line (document_id, submission_round, step, step_department_name,
                                           step_department_type, step_duty_name, approval_line_status,
                                           original_approver_employee_id, approver_employee_id, approver_type,
                                           created_at, created_by, updated_at, updated_by)
                VALUES (?, 1, 2, '경영지원실', 'OFFICE', '실장', 'WAITING', ?, ?, 'HEAD', ?, ?, ?, ?)
                """, document.getDocumentId(), document.getDrafterEmployeeId(), document.getDrafterEmployeeId(),
                now, accountId, now, accountId);
        return document;
    }

    private ApprovalResult approve(Document document, LocalDateTime approvedAt) {
        return (ApprovalResult) document.approve(approvalProcess(document, approvedAt), SESSION_LOGIN_HISTORY_ID);
    }

    private FinalApproval approveLastStep(Document document, LocalDateTime approvedAt) {
        return (FinalApproval) document.approve(approvalProcess(document, approvedAt), SESSION_LOGIN_HISTORY_ID);
    }

    private FinalApproval completeWithApprovedStep(Document document, LocalDateTime approvedAt) {
        FinalApproval finalApproval = approveLastStep(document, approvedAt);
        document.complete(finalApproval, new DocumentNumber(NUMBER_DEPARTMENT_NAME, approvedAt.getYear(), 1));
        documentRepository.saveApprovedStep(document, finalApproval.approvedStep());
        return finalApproval;
    }

    private RejectionResult reject(Document document, LocalDateTime rejectedAt) {
        long drafterEmployeeId = document.getDrafterEmployeeId();
        ApprovalProcessType processType = document.checkApprovableBy(drafterEmployeeId, 1, List.of());
        ApprovalProcess process = new ApprovalProcess(drafterEmployeeId, processType, rejectedAt, REJECTION_REASON,
                new ApproverSignature("박사원", DEPARTMENT_NAME, "사원", null));
        return document.reject(process, SESSION_LOGIN_HISTORY_ID);
    }

    private Document rejectedDocument() {
        Document document = documentRepository.findWithCurrentRoundForUpdate(documentWithTwoSteps().getDocumentId())
                .orElseThrow();
        documentRepository.saveRejection(document, reject(document, LocalDateTime.now(clock)));
        return documentRepository.findByIdForUpdate(document.getDocumentId()).orElseThrow();
    }

    private SubmissionResult resubmit(Document rejected) {
        long documentId = rejected.getDocumentId();
        long drafterEmployeeId = rejected.getDrafterEmployeeId();
        SavedDocumentVersion firstVersion = SavedDocumentVersion.findByDocumentAndRound(jdbcTemplate, documentId, 1);
        Long formId = jdbcTemplate.queryForObject(
                "SELECT form_id FROM form WHERE form_code = ?", Long.class, FORM_CODE
        );
        CurrentFormVersion formVersion = formQueryService.findCurrentByFormId(formId).orElseThrow();
        ApprovalRule firstRoundRule = new ApprovalRule(firstVersion.approvalRuleId(), RuleConditionType.NONE, null, null,
                DepartmentType.TEAM);
        long departmentId = rejected.getDraftDepartmentId();
        return rejected.resubmit(formVersion, firstRoundRule, affiliation(drafterEmployeeId, departmentId),
                selfApprovalLine(drafterEmployeeId, departmentId), SESSION_LOGIN_HISTORY_ID, LocalDateTime.now(clock));
    }

    private String firstRoundOpinion(long documentId) {
        return jdbcTemplate.queryForObject(
                "SELECT opinion FROM approval_line WHERE document_id = ? AND submission_round = 1 AND step = 1",
                String.class, documentId);
    }

    private WithdrawalResult withdraw(Document document, String reason, LocalDateTime withdrawnAt) {
        Withdrawal withdrawal = new Withdrawal(document.getDrafterEmployeeId(), 1, reason, withdrawnAt);
        return document.withdraw(withdrawal, SESSION_LOGIN_HISTORY_ID);
    }

    private ApprovalProcess approvalProcess(Document document, LocalDateTime approvedAt) {
        long drafterEmployeeId = document.getDrafterEmployeeId();
        ApprovalProcessType processType = document.checkApprovableBy(drafterEmployeeId, 1, List.of());
        return new ApprovalProcess(drafterEmployeeId, processType, approvedAt, "확인했습니다",
                new ApproverSignature("박사원", DEPARTMENT_NAME, "사원", null));
    }

    private int finalApprovedHistoryCount(long documentId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM document_history
                WHERE  document_id = ? AND document_event_type = 'FINAL_APPROVED'
                """, Integer.class, documentId));
    }

    private int rejectedHistoryCount(long documentId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM document_history
                WHERE  document_id = ? AND document_event_type = 'REJECTED'
                """, Integer.class, documentId));
    }

    private int withdrawnHistoryCount(long documentId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM document_history
                WHERE  document_id = ? AND document_event_type = 'WITHDRAWN'
                """, Integer.class, documentId));
    }

    private LocalDateTime lineTime(String column, long documentId, int step) {
        return jdbcTemplate.queryForObject(
                "SELECT " + column + " FROM approval_line WHERE document_id = ? AND submission_round = 1 AND step = ?",
                LocalDateTime.class, documentId, step);
    }

    private Submission submittedDocument() {
        Long formId = jdbcTemplate.queryForObject(
                "SELECT form_id FROM form WHERE form_code = ?", Long.class, FORM_CODE
        );
        CurrentFormVersion formVersion = formQueryService.findCurrentByFormId(formId).orElseThrow();
        Long drafterEmployeeId = jdbcTemplate.queryForObject(
                "SELECT employee_id FROM account WHERE account_id = ?", Long.class,
                currentAccountProvider.currentAccountId()
        );
        Long departmentId = jdbcTemplate.queryForObject("SELECT MIN(department_id) FROM department", Long.class);
        Long documentId = documentRepository.save(
                Document.draft(formVersion, drafterEmployeeId, "휴가 신청", BODY_WITH_QUOTES, true, LocalDateTime.now(clock)));

        Document document = documentRepository.findByIdForUpdate(documentId).orElseThrow();
        SubmissionResult result = document.submit(formVersion, noneRule(formId),
                affiliation(drafterEmployeeId, departmentId), selfApprovalLine(drafterEmployeeId, departmentId),
                SESSION_LOGIN_HISTORY_ID, LocalDateTime.now(clock));
        return new Submission(document, result);
    }

    private ApprovalRule noneRule(long formId) {
        LocalDateTime now = LocalDateTime.now(clock);
        Long accountId = currentAccountProvider.currentAccountId();
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO approval_rule (form_id, rule_condition_type, final_approval_department_type, start_date,
                                               created_at, created_by, updated_at, updated_by, version)
                    VALUES (?, 'NONE', 'TEAM', ?, ?, ?, ?, ?, 0)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setObject(1, formId);
            statement.setObject(2, now.toLocalDate());
            statement.setObject(3, now);
            statement.setObject(4, accountId);
            statement.setObject(5, now);
            statement.setObject(6, accountId);
            return statement;
        }, keyHolder);
        long approvalRuleId = Objects.requireNonNull(keyHolder.getKey()).longValue();
        return new ApprovalRule(approvalRuleId, RuleConditionType.NONE, null, null, DepartmentType.TEAM);
    }

    private EmployeeAffiliation affiliation(long drafterEmployeeId, long departmentId) {
        return new EmployeeAffiliation(drafterEmployeeId, "박사원", departmentId, DEPARTMENT_NAME,
                DepartmentType.TEAM, null, "사원");
    }

    private ApprovalLine selfApprovalLine(long drafterEmployeeId, long departmentId) {
        ApprovalLineDepartments departments = new ApprovalLineDepartments(
                List.of(new ChainDepartment(departmentId, DEPARTMENT_NAME, DepartmentType.TEAM, 0)),
                List.of(),
                List.of());
        return departments.createApprovalLine(new ApprovalLineDrafter(drafterEmployeeId, null), DepartmentType.TEAM);
    }

    private void insertViewLog(long documentId, LocalDateTime viewedAt, long accountId) {
        jdbcTemplate.update("""
                INSERT INTO document_view_log (document_id, submission_round, view_route_type, view_action_type,
                                               access_basis_type, created_at, created_by)
                VALUES (?, 1, 'NORMAL', 'VIEW', 'DRAFTER', ?, ?)
                """, documentId, viewedAt, accountId);
    }

    private record Submission(Document document, SubmissionResult result) {
    }
}
