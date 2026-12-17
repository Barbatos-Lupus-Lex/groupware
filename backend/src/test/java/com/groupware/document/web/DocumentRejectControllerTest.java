package com.groupware.document.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.form.FormFixture;
import com.groupware.form.RuleConditionType;
import com.groupware.organization.DepartmentType;
import com.groupware.organization.DutyType;
import com.groupware.organization.OrganizationFixture;
import com.groupware.organization.OrganizationFixture.FixtureDepartment;
import com.groupware.organization.OrganizationFixture.FixtureGrade;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@AutoConfigureMockMvc
public class DocumentRejectControllerTest {

    private static final long LOGIN_HISTORY_ID = 4321L;
    private static final String NO_LOGIN_PASSWORD_HASH = "NO-LOGIN-TEST-ACCOUNT";
    private static final String DRAFT_BODY = "휴가를 신청합니다.";
    private static final String REJECTION_REASON = "예산 근거를 붙여 주세요";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    private long firstRegularAccountId;
    private long formId;
    private OrganizationFixture organization;
    private long teamHeadId;
    private long proxyId;
    private long drafterAccountId;
    private long teamHeadAccountId;
    private long officeHeadAccountId;
    private long proxyAccountId;

    @Autowired
    DocumentRejectControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate, Clock clock) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
    }

    @BeforeEach
    void setUp() {
        firstRegularAccountId = findFirstRegularAccountId();
        LocalDate today = LocalDate.now(clock);

        FormFixture form = FormFixture.prepare(jdbcTemplate, firstRegularAccountId, clock);
        formId = form.activeForm();
        form.formVersion(formId, 1);
        form.approvalRule(formId, RuleConditionType.NONE, null, null, DepartmentType.OFFICE, today, null);

        organization = OrganizationFixture.prepare(jdbcTemplate, firstRegularAccountId, clock, today, today);
        FixtureGrade grade = organization.grade();
        FixtureDepartment office = organization.department("실", DepartmentType.OFFICE, organization.companyId());
        FixtureDepartment team = organization.department("팀", DepartmentType.TEAM, office.id());

        long officeHeadId = organization.employee("실장B", office.id(), grade.id());
        organization.duty(officeHeadId, office.id(), DutyType.HEAD, today, null);
        teamHeadId = organization.employee("팀장A", team.id(), grade.id());
        organization.duty(teamHeadId, team.id(), DutyType.HEAD, today, null);
        long drafterId = organization.employee("기안자C", team.id(), grade.id());
        proxyId = organization.employee("대결자D", team.id(), grade.id());

        drafterAccountId = insertAccount(drafterId);
        teamHeadAccountId = insertAccount(teamHeadId);
        officeHeadAccountId = insertAccount(officeHeadId);
        proxyAccountId = insertAccount(proxyId);
    }

    @Test
    @DisplayName("지금 차례인 팀장이 사유를 적어 반려하면 200과 반려 상태를 돌려주고, 팀장 칸은 사유가 담긴 반려, 실장 칸은 중단, 문서는 반려가 되며 상신한 본문이 작업본으로 돌아온다.")
    void teamHeadRejectsAndOfficeHeadStepStops() throws Exception {
        long documentId = submittedDocument();

        reject(teamHeadAccountId, documentId, rejectJson(1, REJECTION_REASON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(documentId))
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.submissionRound").value(1));

        Map<String, Object> first = line(documentId, 1);
        assertThat(first.get("approval_line_status")).isEqualTo("REJECTED");
        assertThat(first.get("actual_approver_employee_id")).isEqualTo(teamHeadId);
        assertThat(first.get("approval_process_type")).isEqualTo("SELF");
        assertThat(first.get("opinion")).isEqualTo(REJECTION_REASON);
        assertThat(first.get("signer_name")).isEqualTo("팀장A");
        assertThat(line(documentId, 2).get("approval_line_status")).isEqualTo("STOPPED");

        Map<String, Object> document = jdbcTemplate.queryForMap("""
                SELECT document_status, working_content->>'$.body' AS body
                FROM   document
                WHERE  document_id = ?
                """, documentId);
        assertThat(document.get("document_status")).isEqualTo("REJECTED");
        assertThat(document.get("body")).isEqualTo(DRAFT_BODY);
        Long sessionLoginHistoryId = jdbcTemplate.queryForObject("""
                SELECT session_login_history_id
                FROM   document_history
                WHERE  document_id = ?
                AND    document_event_type = 'REJECTED'
                """, Long.class, documentId);
        assertThat(sessionLoginHistoryId).isEqualTo(LOGIN_HISTORY_ID);
    }

    @Test
    @DisplayName("팀장의 대결자가 반려하면 칸의 결재자는 팀장 그대로이고, 실제 처리자는 대결자, 처리 유형은 대결(PROXY)로 저장된다.")
    void proxyRejectionIsSavedAsProxy() throws Exception {
        long documentId = submittedDocument();
        LocalDateTime startAt = LocalDateTime.now(clock);
        organization.proxy(teamHeadId, proxyId, startAt, startAt.plusDays(1), null);

        reject(proxyAccountId, documentId, rejectJson(1, REJECTION_REASON))
                .andExpect(status().isOk());

        Map<String, Object> first = line(documentId, 1);
        assertThat(first.get("approval_line_status")).isEqualTo("REJECTED");
        assertThat(first.get("approver_employee_id")).isEqualTo(teamHeadId);
        assertThat(first.get("actual_approver_employee_id")).isEqualTo(proxyId);
        assertThat(first.get("approval_process_type")).isEqualTo("PROXY");
        assertThat(first.get("signer_name")).isEqualTo("대결자D");
    }

    @Test
    @DisplayName("사유가 없거나 공백뿐이거나 1000자를 넘으면 400과 INVALID_REQUEST를 돌려주고, 앞뒤 공백을 지운 1000자 사유로는 반려된다.")
    void reasonIsRequiredAndLimitedTo1000Characters() throws Exception {
        long documentId = submittedDocument();
        String maxReason = "가".repeat(1000);

        reject(teamHeadAccountId, documentId, "{\"submissionRound\": 1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        reject(teamHeadAccountId, documentId, rejectJson(1, "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        reject(teamHeadAccountId, documentId, rejectJson(1, "가".repeat(1001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        assertThat(line(documentId, 1).get("approval_line_status")).isEqualTo("CURRENT");

        reject(teamHeadAccountId, documentId, rejectJson(1, "  " + maxReason + "  "))
                .andExpect(status().isOk());

        assertThat(line(documentId, 1).get("opinion")).isEqualTo(maxReason);
    }

    @Test
    @DisplayName("반려 요청에 회차가 빠지면 400과 INVALID_REQUEST를 돌려준다.")
    void missingSubmissionRoundReturnsBadRequest() throws Exception {
        long documentId = submittedDocument();

        reject(teamHeadAccountId, documentId, "{\"opinion\": \"" + REJECTION_REASON + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("팀장이 본 회차와 지금 회차가 다르면 409와 DOCUMENT_RESUBMITTED를 돌려준다.")
    void staleRoundReturnsResubmitted() throws Exception {
        long documentId = submittedDocument();

        reject(teamHeadAccountId, documentId, rejectJson(2, REJECTION_REASON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_RESUBMITTED"));
    }

    @Test
    @DisplayName("아직 차례가 오지 않은 실장이 반려하면 409와 NOT_APPROVAL_TURN을 돌려준다.")
    void officeHeadBeforeTurnReturnsConflict() throws Exception {
        long documentId = submittedDocument();

        reject(officeHeadAccountId, documentId, rejectJson(1, REJECTION_REASON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_APPROVAL_TURN"));
    }

    @Test
    @DisplayName("결재선과 관계없는 사원이 반려하면 404와 DOCUMENT_NOT_FOUND를 돌려준다.")
    void unrelatedEmployeeReturnsNotFound() throws Exception {
        long documentId = submittedDocument();

        reject(firstRegularAccountId, documentId, rejectJson(1, REJECTION_REASON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("사원이 아닌 비상 계정이 반려하면 403과 APPROVER_NOT_EMPLOYEE를 돌려준다.")
    void emergencyAccountReturnsForbidden() throws Exception {
        long documentId = submittedDocument();

        reject(findEmergencyAccountId(), documentId, rejectJson(1, REJECTION_REASON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("APPROVER_NOT_EMPLOYEE"));
    }

    @Test
    @DisplayName("이미 반려된 문서를 다시 반려하거나 승인하면 409와 DOCUMENT_NOT_IN_PROGRESS를 돌려주고, 반려 이력은 한 건이다.")
    void rejectedDocumentCannotBeRejectedOrApprovedAgain() throws Exception {
        long documentId = submittedDocument();
        reject(teamHeadAccountId, documentId, rejectJson(1, REJECTION_REASON))
                .andExpect(status().isOk());

        reject(teamHeadAccountId, documentId, rejectJson(1, REJECTION_REASON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_IN_PROGRESS"));
        mockMvc.perform(post("/api/documents/" + documentId + "/approve")
                        .with(csrf())
                        .with(authentication(loggedIn(teamHeadAccountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"submissionRound\": 1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_IN_PROGRESS"));

        assertThat(rejectedHistoryCount(documentId)).isEqualTo(1);
    }

    private long submittedDocument() throws Exception {
        String body = """
                {"formId": %d, "title": "휴가 신청", "workingContent": {"body": "%s"}, "urgent": false}"""
                .formatted(formId, DRAFT_BODY);
        MvcResult result = mockMvc.perform(post("/api/documents")
                        .with(csrf())
                        .with(authentication(loggedIn(drafterAccountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        long documentId = JsonPath.parse(result.getResponse().getContentAsString())
                .read("$.documentId", Long.class);
        mockMvc.perform(post("/api/documents/" + documentId + "/submit")
                        .with(csrf())
                        .with(authentication(loggedIn(drafterAccountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": 0}"))
                .andExpect(status().isOk());
        return documentId;
    }

    private ResultActions reject(long accountId, long documentId, String body) throws Exception {
        return mockMvc.perform(post("/api/documents/" + documentId + "/reject")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String rejectJson(int submissionRound, String opinion) {
        return """
                {"submissionRound": %d, "opinion": "%s"}""".formatted(submissionRound, opinion);
    }

    private Map<String, Object> line(long documentId, int step) {
        return jdbcTemplate.queryForMap("""
                SELECT approval_line_status, approver_employee_id, actual_approver_employee_id,
                       approval_process_type, opinion, signer_name
                FROM   approval_line
                WHERE  document_id = ? AND submission_round = 1 AND step = ?
                """, documentId, step);
    }

    private int rejectedHistoryCount(long documentId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM document_history
                WHERE  document_id = ? AND document_event_type = 'REJECTED'
                """, Integer.class, documentId));
    }

    private Authentication loggedIn(long accountId) {
        AuthenticatedAccount authenticatedAccount = new AuthenticatedAccount(accountId, LOGIN_HISTORY_ID);
        return UsernamePasswordAuthenticationToken.authenticated(authenticatedAccount, null, List.of());
    }

    private long insertAccount(long employeeId) {
        LocalDateTime now = LocalDateTime.now(clock);
        String loginId = "test_" + UUID.randomUUID().toString().substring(0, 8);
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO account (account_type, employee_id, login_id, password_hash, failed_login_count,
                                         created_by, created_at, updated_by, updated_at, version)
                    VALUES ('REGULAR', ?, ?, ?, 0, ?, ?, ?, ?, 0)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setObject(1, employeeId);
            statement.setObject(2, loginId);
            statement.setObject(3, NO_LOGIN_PASSWORD_HASH);
            statement.setObject(4, firstRegularAccountId);
            statement.setObject(5, now);
            statement.setObject(6, firstRegularAccountId);
            statement.setObject(7, now);
            return statement;
        }, keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    private long findFirstRegularAccountId() {
        return jdbcTemplate.queryForObject(
                "SELECT MIN(account_id) FROM account WHERE account_type = 'REGULAR'", Long.class);
    }

    private long findEmergencyAccountId() {
        return jdbcTemplate.queryForObject(
                "SELECT account_id FROM account WHERE account_type = 'EMERGENCY'", Long.class);
    }
}
