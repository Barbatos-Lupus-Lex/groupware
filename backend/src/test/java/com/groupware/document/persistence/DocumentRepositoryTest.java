package com.groupware.document.persistence;

import com.groupware.account.WithRegularAccount;
import com.groupware.common.BusinessException;
import com.groupware.common.CurrentAccountProvider;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.ApprovalLine;
import com.groupware.document.domain.ApprovalLineDepartments;
import com.groupware.document.domain.ApprovalLineDrafter;
import com.groupware.document.domain.ContentHash;
import com.groupware.document.domain.Document;
import com.groupware.document.domain.DocumentStatus;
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
import java.util.Map;
import java.util.Objects;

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

        Document found = documentRepository.findById(documentId).orElseThrow();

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
        assertThat(documentRepository.findById(Long.MAX_VALUE)).isEmpty();
    }

    @Test
    @WithRegularAccount
    @DisplayName("임시저장 문서를 처음 상신해 저장하면 문서가 IN_PROGRESS, 회차 1이 되고, 기안 부서와 관리 부서가 채워지며, 작업본이 비워지고 version이 1 오른다.")
    void savesSubmittedDocument() {
        Document document = submittedDocument();

        documentRepository.saveSubmission(document);

        Map<String, Object> saved = jdbcTemplate.queryForMap("""
                SELECT document_status,
                       submission_round,
                       draft_department_id,
                       managing_department_id,
                       working_content,
                       working_saved_at,
                       version
                FROM   document
                WHERE  document_id = ?
                """, document.getDocumentId());
        LocalDateTime lastSubmittedAt = jdbcTemplate.queryForObject(
                "SELECT last_submitted_at FROM document WHERE document_id = ?", LocalDateTime.class,
                document.getDocumentId()
        );
        assertThat(saved.get("document_status")).isEqualTo("IN_PROGRESS");
        assertThat(saved.get("submission_round")).isEqualTo(1);
        assertThat(saved.get("draft_department_id")).isEqualTo(document.getDraftDepartmentId());
        assertThat(saved.get("managing_department_id")).isEqualTo(document.getDraftDepartmentId());
        assertThat(lastSubmittedAt).isEqualTo(document.getLastSubmittedAt());
        assertThat(saved.get("working_content")).isNull();
        assertThat(saved.get("working_saved_at")).isNull();
        assertThat(saved.get("version")).isEqualTo(1);
    }

    @Test
    @WithRegularAccount
    @DisplayName("상신하면 확정본의 내용 해시와 상신 이력의 내용 해시가 같고, 저장된 확정본 글자로 다시 계산해도 같은 값이 나온다.")
    void versionAndHistoryShareContentHash() {
        Document document = submittedDocument();

        documentRepository.saveSubmission(document);

        Map<String, Object> version = jdbcTemplate.queryForMap("""
                SELECT content,
                       form_version_id,
                       renderer_version,
                       content_hash
                FROM   document_version
                WHERE  document_id = ?
                AND    submission_round = 1
                """, document.getDocumentId());
        Map<String, Object> history = jdbcTemplate.queryForMap("""
                SELECT document_event_type,
                       business_actor_employee_id,
                       session_login_history_id,
                       content_hash
                FROM   document_history
                WHERE  document_id = ?
                AND    submission_round = 1
                """, document.getDocumentId());
        String recalculated = ContentHash.of((String) version.get("content"),
                (Long) version.get("form_version_id"), (String) version.get("renderer_version")).value();
        assertThat(history.get("content_hash")).isEqualTo(version.get("content_hash"));
        assertThat(recalculated).isEqualTo(version.get("content_hash"));
        assertThat(history.get("document_event_type")).isEqualTo("SUBMITTED");
        assertThat(history.get("business_actor_employee_id")).isEqualTo(document.getDrafterEmployeeId());
        assertThat(history.get("session_login_history_id")).isEqualTo(SESSION_LOGIN_HISTORY_ID);
    }

    @Test
    @WithRegularAccount
    @DisplayName("상신하면 확정본에 작업본과 같은 {\"body\": 본문} 모양의 글자, 렌더러 버전 R1, 상신 때의 기안자 서명이 남는다.")
    void storesVersionContentAndRendererVersion() {
        Document document = submittedDocument();

        documentRepository.saveSubmission(document);

        Map<String, Object> version = jdbcTemplate.queryForMap("""
                SELECT content,
                       renderer_version,
                       approval_rule_id,
                       drafter_name,
                       drafter_department_name,
                       drafter_grade_name,
                       drafter_duty_name,
                       created_by
                FROM   document_version
                WHERE  document_id = ?
                AND    submission_round = 1
                """, document.getDocumentId());
        assertThat(version.get("content")).isEqualTo(VERSION_CONTENT);
        assertThat(version.get("renderer_version")).isEqualTo("R1");
        assertThat(version.get("approval_rule_id")).isEqualTo(document.getNewVersion().approvalRuleId());
        assertThat(version.get("drafter_name")).isEqualTo("박사원");
        assertThat(version.get("drafter_department_name")).isEqualTo(DEPARTMENT_NAME);
        assertThat(version.get("drafter_grade_name")).isEqualTo("사원");
        assertThat(version.get("drafter_duty_name")).isNull();
        assertThat(version.get("created_by")).isEqualTo(currentAccountProvider.currentAccountId());
    }

    @Test
    @WithRegularAccount
    @DisplayName("부서장이 없는 부서의 사원이 상신하면 본인 결재 칸 하나가 CURRENT로, 상신 시각을 도착 시각으로 저장된다.")
    void savesFirstApprovalLineAsCurrent() {
        Document document = submittedDocument();

        documentRepository.saveSubmission(document);

        List<Map<String, Object>> lines = jdbcTemplate.queryForList("""
                SELECT step,
                       step_department_name,
                       approval_line_status,
                       original_approver_employee_id,
                       approver_employee_id,
                       created_by,
                       updated_by
                FROM   approval_line
                WHERE  document_id = ?
                AND    submission_round = 1
                """, document.getDocumentId());
        LocalDateTime arrivedAt = jdbcTemplate.queryForObject(
                "SELECT arrived_at FROM approval_line WHERE document_id = ? AND submission_round = 1 AND step = 1",
                LocalDateTime.class, document.getDocumentId()
        );
        Long accountId = currentAccountProvider.currentAccountId();
        assertThat(lines).hasSize(1);
        Map<String, Object> line = lines.getFirst();
        assertThat(line.get("step")).isEqualTo(1);
        assertThat(line.get("step_department_name")).isEqualTo(DEPARTMENT_NAME);
        assertThat(line.get("approval_line_status")).isEqualTo("CURRENT");
        assertThat(line.get("original_approver_employee_id")).isEqualTo(document.getDrafterEmployeeId());
        assertThat(line.get("approver_employee_id")).isEqualTo(document.getDrafterEmployeeId());
        assertThat(arrivedAt).isEqualTo(document.getLastSubmittedAt());
        assertThat(line.get("created_by")).isEqualTo(accountId);
        assertThat(line.get("updated_by")).isEqualTo(accountId);
    }

    @Test
    @WithRegularAccount
    @DisplayName("상신하는 사이에 다른 곳에서 먼저 저장해 문서 version이 바뀌었으면 DOCUMENT_VERSION_CONFLICT로 거절한다.")
    void rejectsSubmissionWhenVersionChanged() {
        Document document = submittedDocument();
        jdbcTemplate.update("UPDATE document SET version = version + 1 WHERE document_id = ?", document.getDocumentId());

        assertThatThrownBy(() -> documentRepository.saveSubmission(document))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_VERSION_CONFLICT);
    }

    private Document submittedDocument() {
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

        Document document = documentRepository.findById(documentId).orElseThrow();
        document.submit(formVersion, noneRule(formId), affiliation(drafterEmployeeId, departmentId),
                selfApprovalLine(drafterEmployeeId, departmentId), SESSION_LOGIN_HISTORY_ID, LocalDateTime.now(clock));
        return document;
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
}
