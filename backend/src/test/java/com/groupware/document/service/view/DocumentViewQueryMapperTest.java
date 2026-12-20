package com.groupware.document.service.view;

import com.groupware.account.WithRegularAccount;
import com.groupware.common.CurrentAccountProvider;
import com.groupware.document.domain.*;
import com.groupware.document.domain.code.ApprovalLineStatus;
import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.code.DocumentStatus;
import com.groupware.document.domain.process.ApprovalProcess;
import com.groupware.document.domain.process.RejectionResult;
import com.groupware.document.domain.process.SubmissionResult;
import com.groupware.document.domain.value.ApproverSignature;
import com.groupware.document.persistence.DocumentRepository;
import com.groupware.form.ApprovalRule;
import com.groupware.form.CurrentFormVersion;
import com.groupware.form.FormQueryService;
import com.groupware.form.RuleConditionType;
import com.groupware.organization.ChainDepartment;
import com.groupware.organization.DepartmentType;
import com.groupware.organization.EmployeeAffiliation;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class DocumentViewQueryMapperTest {

    private static final String FORM_CODE = "DRAFT_GENERAL";
    private static final String BODY_WITH_QUOTES = "그는 \"좋다\"고 했다\n둘째 줄";
    private static final String EDITED_WORKING_CONTENT = "{\"body\":\"고치는 중인 본문\"}";
    private static final String DEPARTMENT_NAME = "인사팀";
    private static final long SESSION_LOGIN_HISTORY_ID = 1L;
    private static final String REJECTION_REASON = "예산 근거를 붙여 주세요";

    @Autowired
    private DocumentViewQueryMapper documentViewQueryMapper;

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

    @Test
    @WithRegularAccount
    @DisplayName("임시저장 문서를 보면 본문은 작업본에서, 기안자 이름은 지금 사원 이름에서 오고, 기안자 부서와 회차는 비어 있으며 결재 기록은 없다.")
    void showsDraftWithWorkingBodyAndCurrentDrafterName() {
        long drafterEmployeeId = currentDrafterEmployeeId();
        Long documentId = documentRepository.save(Document.draft(currentFormVersion(), drafterEmployeeId, "휴가 신청",
                BODY_WITH_QUOTES, true, LocalDateTime.now(clock)));

        DocumentViewHeader header = documentViewQueryMapper.findHeader(documentId).orElseThrow();

        assertThat(header.documentStatus()).isEqualTo(DocumentStatus.DRAFT);
        assertThat(header.title()).isEqualTo("휴가 신청");
        assertThat(header.urgent()).isTrue();
        assertThat(header.body()).isEqualTo(BODY_WITH_QUOTES);
        assertThat(header.drafterName()).isEqualTo(employeeName(drafterEmployeeId));
        assertThat(header.drafterDepartmentName()).isNull();
        assertThat(header.submissionRound()).isNull();
        assertThat(documentViewQueryMapper.findApprovalLines(documentId)).isEmpty();
    }

    @Test
    @WithRegularAccount
    @DisplayName("상신한 문서를 보면 본문은 확정본에서, 기안자 정보는 상신 때 서명에서 오고, 지금 칸에는 결재자 이름이 있다.")
    void showsSubmittedDocumentWithVersionBodyAndSignature() {
        Document document = singleStepDocument();

        DocumentViewHeader header = documentViewQueryMapper.findHeader(document.getDocumentId()).orElseThrow();
        List<DocumentViewApprovalLine> lines = documentViewQueryMapper.findApprovalLines(document.getDocumentId());

        assertThat(header.documentStatus()).isEqualTo(DocumentStatus.IN_PROGRESS);
        assertThat(header.submissionRound()).isEqualTo(1);
        assertThat(header.body()).isEqualTo(BODY_WITH_QUOTES);
        assertThat(header.formName()).isEqualTo(formName(document.getDocumentId()));
        assertThat(header.drafterName()).isEqualTo("박사원");
        assertThat(header.drafterDepartmentName()).isEqualTo(DEPARTMENT_NAME);
        assertThat(header.drafterGradeName()).isEqualTo("사원");
        assertThat(header.lastSubmittedAt()).isEqualTo(document.getLastSubmittedAt());
        assertThat(lines).hasSize(1);
        assertThat(lines.getFirst().approvalLineStatus()).isEqualTo(ApprovalLineStatus.CURRENT);
        assertThat(lines.getFirst().approverName()).isEqualTo(employeeName(document.getDrafterEmployeeId()));
        assertThat(lines.getFirst().signerName()).isNull();
    }

    @Test
    @WithRegularAccount
    @DisplayName("반려된 문서는 작업본을 고치는 중이어도 확정본 본문을 보이고, 반려한 칸은 서명과 사유를, 멈춘 칸은 이름 없이 부서만 보인다.")
    void showsRejectedDocumentWithVersionBodyAndRejectedLine() {
        Document document = rejectedDocument();
        jdbcTemplate.update("UPDATE document SET working_content = ? WHERE document_id = ?",
                EDITED_WORKING_CONTENT, document.getDocumentId());

        DocumentViewHeader header = documentViewQueryMapper.findHeader(document.getDocumentId()).orElseThrow();
        List<DocumentViewApprovalLine> lines = documentViewQueryMapper.findApprovalLines(document.getDocumentId());

        assertThat(header.documentStatus()).isEqualTo(DocumentStatus.REJECTED);
        assertThat(header.body()).isEqualTo(BODY_WITH_QUOTES);
        assertThat(lines).hasSize(2);
        DocumentViewApprovalLine rejected = lines.get(0);
        assertThat(rejected.approvalLineStatus()).isEqualTo(ApprovalLineStatus.REJECTED);
        assertThat(rejected.approverName()).isNull();
        assertThat(rejected.signerName()).isEqualTo("박사원");
        assertThat(rejected.approvalProcessType()).isEqualTo(ApprovalProcessType.SELF);
        assertThat(rejected.opinion()).isEqualTo(REJECTION_REASON);
        assertThat(rejected.processedAt()).isNotNull();
        DocumentViewApprovalLine stopped = lines.get(1);
        assertThat(stopped.approvalLineStatus()).isEqualTo(ApprovalLineStatus.STOPPED);
        assertThat(stopped.approverName()).isNull();
        assertThat(stopped.signerName()).isNull();
        assertThat(stopped.stepDepartmentName()).isEqualTo("경영지원실");
    }

    @Test
    @WithRegularAccount
    @DisplayName("반려 뒤 회차 2로 올라간 문서는 회차 2의 칸을 먼저, 그다음 회차 1의 반려 기록을 칸 차례대로 보인다.")
    void showsLinesOfAllRoundsNewestRoundFirst() {
        Document document = rejectedDocument();
        startSecondRound(document.getDocumentId(), document.getDrafterEmployeeId());

        DocumentViewHeader header = documentViewQueryMapper.findHeader(document.getDocumentId()).orElseThrow();
        List<DocumentViewApprovalLine> lines = documentViewQueryMapper.findApprovalLines(document.getDocumentId());

        assertThat(header.submissionRound()).isEqualTo(2);
        assertThat(header.body()).isEqualTo(BODY_WITH_QUOTES);
        assertThat(lines)
                .extracting(line -> line.submissionRound(), line -> line.step(), line -> line.approvalLineStatus())
                .containsExactly(
                        tuple(2, 1, ApprovalLineStatus.CURRENT),
                        tuple(1, 1, ApprovalLineStatus.REJECTED),
                        tuple(1, 2, ApprovalLineStatus.STOPPED));
        assertThat(lines.get(0).approverName()).isEqualTo(employeeName(document.getDrafterEmployeeId()));
        assertThat(lines.get(1).opinion()).isEqualTo(REJECTION_REASON);
    }

    private Document singleStepDocument() {
        Submission submission = submittedDocument();
        documentRepository.saveSubmission(submission.document(), submission.result());
        return submission.document();
    }

    private Document rejectedDocument() {
        Submission submission = submittedDocument();
        Document submitted = submission.document();
        documentRepository.saveSubmission(submitted, submission.result());
        LocalDateTime now = LocalDateTime.now(clock);
        Long accountId = currentAccountProvider.currentAccountId();
        jdbcTemplate.update("""
                INSERT INTO approval_line (document_id, submission_round, step, step_department_name,
                                           step_department_type, step_duty_name, approval_line_status,
                                           original_approver_employee_id, approver_employee_id, approver_type,
                                           created_at, created_by, updated_at, updated_by)
                VALUES (?, 1, 2, '경영지원실', 'OFFICE', '실장', 'WAITING', ?, ?, 'HEAD', ?, ?, ?, ?)
                """, submitted.getDocumentId(), submitted.getDrafterEmployeeId(), submitted.getDrafterEmployeeId(),
                now, accountId, now, accountId);
        Document document = documentRepository.findWithCurrentRoundForUpdate(submitted.getDocumentId()).orElseThrow();
        documentRepository.saveRejection(document, reject(document, LocalDateTime.now(clock)));
        return document;
    }

    private void startSecondRound(long documentId, long approverEmployeeId) {
        LocalDateTime now = LocalDateTime.now(clock);
        Long accountId = currentAccountProvider.currentAccountId();
        jdbcTemplate.update("""
                INSERT INTO document_version (document_id, submission_round, form_version_id, content, renderer_version,
                                              content_hash, approval_rule_id, rule_condition_value, drafter_name,
                                              drafter_department_name, drafter_grade_name, drafter_duty_name,
                                              created_at, created_by)
                SELECT document_id, 2, form_version_id, content, renderer_version, content_hash, approval_rule_id,
                       rule_condition_value, drafter_name, drafter_department_name, drafter_grade_name,
                       drafter_duty_name, created_at, created_by
                FROM   document_version
                WHERE  document_id = ? AND submission_round = 1
                """, documentId);
        jdbcTemplate.update("""
                UPDATE document
                SET    document_status = 'IN_PROGRESS', submission_round = 2,
                       working_content = NULL, working_saved_at = NULL
                WHERE  document_id = ?
                """, documentId);
        jdbcTemplate.update("""
                INSERT INTO approval_line (document_id, submission_round, step, step_department_name,
                                           step_department_type, approval_line_status, original_approver_employee_id,
                                           approver_employee_id, approver_type, arrived_at,
                                           created_at, created_by, updated_at, updated_by)
                VALUES (?, 2, 1, ?, 'TEAM', 'CURRENT', ?, ?, 'DRAFTER', ?, ?, ?, ?, ?)
                """, documentId, DEPARTMENT_NAME, approverEmployeeId, approverEmployeeId,
                now, now, accountId, now, accountId);
    }

    private RejectionResult reject(Document document, LocalDateTime rejectedAt) {
        long drafterEmployeeId = document.getDrafterEmployeeId();
        ApprovalProcessType processType = document.checkApprovableBy(drafterEmployeeId, 1, List.of());
        ApprovalProcess process = new ApprovalProcess(drafterEmployeeId, processType, rejectedAt, REJECTION_REASON,
                new ApproverSignature("박사원", DEPARTMENT_NAME, "사원", null));
        return document.reject(process, SESSION_LOGIN_HISTORY_ID);
    }

    private Submission submittedDocument() {
        CurrentFormVersion formVersion = currentFormVersion();
        long drafterEmployeeId = currentDrafterEmployeeId();
        Long departmentId = jdbcTemplate.queryForObject("SELECT MIN(department_id) FROM department", Long.class);
        Long documentId = documentRepository.save(
                Document.draft(formVersion, drafterEmployeeId, "휴가 신청", BODY_WITH_QUOTES, true, LocalDateTime.now(clock)));

        Document document = documentRepository.findByIdForUpdate(documentId).orElseThrow();
        SubmissionResult result = document.submit(formVersion, noneRule(formVersion.formId()),
                affiliation(drafterEmployeeId, departmentId), selfApprovalLine(drafterEmployeeId, departmentId),
                SESSION_LOGIN_HISTORY_ID, LocalDateTime.now(clock));
        return new Submission(document, result);
    }

    private CurrentFormVersion currentFormVersion() {
        Long formId = jdbcTemplate.queryForObject("SELECT form_id FROM form WHERE form_code = ?", Long.class, FORM_CODE);
        return formQueryService.findCurrentByFormId(formId).orElseThrow();
    }

    private long currentDrafterEmployeeId() {
        return Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT employee_id FROM account WHERE account_id = ?", Long.class,
                currentAccountProvider.currentAccountId()));
    }

    private String employeeName(long employeeId) {
        return jdbcTemplate.queryForObject(
                "SELECT employee_name FROM employee WHERE employee_id = ?", String.class, employeeId);
    }

    private String formName(long documentId) {
        return jdbcTemplate.queryForObject("""
                SELECT fv.form_name
                FROM   document AS d
                JOIN   form_version AS fv ON fv.form_version_id = d.form_version_id
                WHERE  d.document_id = ?
                """, String.class, documentId);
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

    private record Submission(Document document, SubmissionResult result) {
    }
}
