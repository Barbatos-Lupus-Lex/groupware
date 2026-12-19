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
public class DocumentWithdrawControllerTest {

    private static final long LOGIN_HISTORY_ID = 4321L;
    private static final String NO_LOGIN_PASSWORD_HASH = "NO-LOGIN-TEST-ACCOUNT";
    private static final String DRAFT_BODY = "휴가를 신청합니다.";
    private static final String WITHDRAWAL_REASON = "첨부 자료를 빠뜨렸습니다";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    private long firstRegularAccountId;
    private long formId;
    private OrganizationFixture organization;
    private long drafterAccountId;
    private long teamHeadAccountId;

    @Autowired
    DocumentWithdrawControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate, Clock clock) {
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
        long teamHeadId = organization.employee("팀장A", team.id(), grade.id());
        organization.duty(teamHeadId, team.id(), DutyType.HEAD, today, null);
        long drafterId = organization.employee("기안자C", team.id(), grade.id());

        drafterAccountId = insertAccount(drafterId);
        teamHeadAccountId = insertAccount(teamHeadId);
    }

    @Test
    @DisplayName("아무도 승인하지 않은 문서를 기안자가 사유를 적어 회수하면 200과 임시저장(DRAFT)을 돌려주고, 팀장·실장 칸은 모두 중단, 상신한 본문이 작업본으로 돌아오며, 사유와 로그인 기록이 담긴 회수 이력이 남는다.")
    void drafterWithdrawsBeforeApproval() throws Exception {
        long documentId = submittedDocument();

        withdraw(drafterAccountId, documentId, withdrawJson(1, WITHDRAWAL_REASON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(documentId))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.submissionRound").value(1));

        assertThat(line(documentId, 1).get("approval_line_status")).isEqualTo("STOPPED");
        assertThat(line(documentId, 2).get("approval_line_status")).isEqualTo("STOPPED");
        Map<String, Object> document = jdbcTemplate.queryForMap("""
                SELECT document_status, working_content->>'$.body' AS body
                FROM   document
                WHERE  document_id = ?
                """, documentId);
        assertThat(document.get("document_status")).isEqualTo("DRAFT");
        assertThat(document.get("body")).isEqualTo(DRAFT_BODY);
        Map<String, Object> history = jdbcTemplate.queryForMap("""
                SELECT reason, session_login_history_id
                FROM   document_history
                WHERE  document_id = ? AND document_event_type = 'WITHDRAWN'
                """, documentId);
        assertThat(history.get("reason")).isEqualTo(WITHDRAWAL_REASON);
        assertThat(history.get("session_login_history_id")).isEqualTo(LOGIN_HISTORY_ID);
    }

    @Test
    @DisplayName("사유를 빼거나 공백만 적어 회수하면 200이고, 회수 이력의 사유는 NULL이다.")
    void reasonIsOptionalAndBlankIsSavedAsNull() throws Exception {
        long withoutReason = submittedDocument();
        long blankReason = submittedDocument();

        withdraw(drafterAccountId, withoutReason, "{\"submissionRound\": 1}")
                .andExpect(status().isOk());
        withdraw(drafterAccountId, blankReason, withdrawJson(1, "   "))
                .andExpect(status().isOk());

        assertThat(withdrawnReason(withoutReason)).isNull();
        assertThat(withdrawnReason(blankReason)).isNull();
    }

    @Test
    @DisplayName("1000자를 넘는 사유는 400과 INVALID_REQUEST를 돌려주고, 앞뒤 공백을 지운 1000자 사유로는 회수된다.")
    void reasonIsLimitedTo1000Characters() throws Exception {
        long documentId = submittedDocument();
        String maxReason = "가".repeat(1000);

        withdraw(drafterAccountId, documentId, withdrawJson(1, "가".repeat(1001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        assertThat(line(documentId, 1).get("approval_line_status")).isEqualTo("CURRENT");

        withdraw(drafterAccountId, documentId, withdrawJson(1, "  " + maxReason + "  "))
                .andExpect(status().isOk());

        assertThat(withdrawnReason(documentId)).isEqualTo(maxReason);
    }

    @Test
    @DisplayName("회수 요청에 회차가 빠지면 400과 INVALID_REQUEST를 돌려준다.")
    void missingSubmissionRoundReturnsBadRequest() throws Exception {
        long documentId = submittedDocument();

        withdraw(drafterAccountId, documentId, "{\"reason\": \"" + WITHDRAWAL_REASON + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("지금 차례인 팀장이 회수를 부르면 기안자가 아니므로 404와 DOCUMENT_NOT_FOUND를 돌려주고, 문서는 그대로 결재 중이다.")
    void teamHeadCannotWithdraw() throws Exception {
        long documentId = submittedDocument();

        withdraw(teamHeadAccountId, documentId, withdrawJson(1, WITHDRAWAL_REASON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));

        assertThat(line(documentId, 1).get("approval_line_status")).isEqualTo("CURRENT");
    }

    @Test
    @DisplayName("사원이 아닌 비상 계정이 회수를 부르면 404와 DOCUMENT_NOT_FOUND를 돌려준다.")
    void emergencyAccountReturnsNotFound() throws Exception {
        long documentId = submittedDocument();

        withdraw(findEmergencyAccountId(), documentId, withdrawJson(1, WITHDRAWAL_REASON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("팀장이 승인한 뒤에 기안자가 회수하면 409와 APPROVAL_ALREADY_STARTED를 돌려주고, 실장 칸은 그대로 지금 차례다.")
    void withdrawalAfterApprovalReturnsConflict() throws Exception {
        long documentId = submittedDocument();
        approve(teamHeadAccountId, documentId)
                .andExpect(status().isOk());

        withdraw(drafterAccountId, documentId, withdrawJson(1, WITHDRAWAL_REASON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("APPROVAL_ALREADY_STARTED"));

        assertThat(line(documentId, 2).get("approval_line_status")).isEqualTo("CURRENT");
        assertThat(withdrawnHistoryCount(documentId)).isZero();
    }

    @Test
    @DisplayName("기안자가 본 회차와 지금 회차가 다르면 409와 DOCUMENT_RESUBMITTED를 돌려준다.")
    void staleRoundReturnsResubmitted() throws Exception {
        long documentId = submittedDocument();

        withdraw(drafterAccountId, documentId, withdrawJson(2, WITHDRAWAL_REASON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_RESUBMITTED"));
    }

    @Test
    @DisplayName("회수된 문서를 다시 회수하거나 팀장이 승인하면 409와 DOCUMENT_NOT_IN_PROGRESS를 돌려주고, 회수 이력은 한 건이다.")
    void withdrawnDocumentCannotBeWithdrawnOrApprovedAgain() throws Exception {
        long documentId = submittedDocument();
        withdraw(drafterAccountId, documentId, withdrawJson(1, WITHDRAWAL_REASON))
                .andExpect(status().isOk());

        withdraw(drafterAccountId, documentId, withdrawJson(1, WITHDRAWAL_REASON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_IN_PROGRESS"));
        approve(teamHeadAccountId, documentId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_IN_PROGRESS"));

        assertThat(withdrawnHistoryCount(documentId)).isEqualTo(1);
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

    private ResultActions withdraw(long accountId, long documentId, String body) throws Exception {
        return mockMvc.perform(post("/api/documents/" + documentId + "/withdraw")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions approve(long accountId, long documentId) throws Exception {
        return mockMvc.perform(post("/api/documents/" + documentId + "/approve")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"submissionRound\": 1}"));
    }

    private String withdrawJson(int submissionRound, String reason) {
        return """
                {"submissionRound": %d, "reason": "%s"}""".formatted(submissionRound, reason);
    }

    private String withdrawnReason(long documentId) {
        return jdbcTemplate.queryForObject("""
                SELECT reason FROM document_history
                WHERE  document_id = ? AND document_event_type = 'WITHDRAWN'
                """, String.class, documentId);
    }

    private Map<String, Object> line(long documentId, int step) {
        return jdbcTemplate.queryForMap("""
                SELECT approval_line_status, approver_employee_id, actual_approver_employee_id,
                       approval_process_type, opinion, signer_name
                FROM   approval_line
                WHERE  document_id = ? AND submission_round = 1 AND step = ?
                """, documentId, step);
    }

    private int withdrawnHistoryCount(long documentId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM document_history
                WHERE  document_id = ? AND document_event_type = 'WITHDRAWN'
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
