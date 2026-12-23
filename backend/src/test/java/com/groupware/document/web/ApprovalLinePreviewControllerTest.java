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
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@AutoConfigureMockMvc
public class ApprovalLinePreviewControllerTest {

    private static final long LOGIN_HISTORY_ID = 4321L;
    private static final String NO_LOGIN_PASSWORD_HASH = "NO-LOGIN-TEST-ACCOUNT";
    private static final String DRAFT_TITLE = "휴가 신청";
    private static final String DRAFT_BODY = "휴가를 신청합니다.";
    private static final String REJECTION_REASON = "예산 근거를 붙여 주세요";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    private long firstRegularAccountId;
    private long formId;
    private FixtureDepartment office;
    private FixtureDepartment team;
    private long drafterAccountId;
    private long teamHeadAccountId;

    @Autowired
    ApprovalLinePreviewControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate, Clock clock) {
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

        OrganizationFixture organization = OrganizationFixture.prepare(jdbcTemplate, firstRegularAccountId, clock,
                today, today);
        FixtureGrade grade = organization.grade();
        office = organization.department("실", DepartmentType.OFFICE, organization.companyId());
        team = organization.department("팀", DepartmentType.TEAM, office.id());

        long officeHeadId = organization.employee("실장B", office.id(), grade.id());
        organization.duty(officeHeadId, office.id(), DutyType.HEAD, today, null);
        long teamHeadId = organization.employee("팀장A", team.id(), grade.id());
        organization.duty(teamHeadId, team.id(), DutyType.HEAD, today, null);
        long drafterId = organization.employee("기안자C", team.id(), grade.id());

        drafterAccountId = insertAccount(drafterId);
        teamHeadAccountId = insertAccount(teamHeadId);
    }

    @Test
    @DisplayName("기안자가 임시저장 문서의 결재선을 미리 보면 200과 팀장·실장 두 칸을 이름·자격과 함께 돌려주고, 아무것도 저장하지 않는다.")
    void drafterPreviewsDraft() throws Exception {
        long documentId = draftDocument();
        int versionBefore = documentVersion(documentId);

        preview(drafterAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calculatedAt").isNotEmpty())
                .andExpect(jsonPath("$.steps.length()").value(2))
                .andExpect(jsonPath("$.steps[0].step").value(1))
                .andExpect(jsonPath("$.steps[0].stepDepartmentName").value(team.name()))
                .andExpect(jsonPath("$.steps[0].approverName").value("팀장A"))
                .andExpect(jsonPath("$.steps[0].approverType").value("HEAD"))
                .andExpect(jsonPath("$.steps[1].step").value(2))
                .andExpect(jsonPath("$.steps[1].stepDepartmentName").value(office.name()))
                .andExpect(jsonPath("$.steps[1].approverName").value("실장B"))
                .andExpect(jsonPath("$.steps[1].approverType").value("HEAD"));

        assertThat(approvalLineCount(documentId)).isZero();
        assertThat(documentStatus(documentId)).isEqualTo("DRAFT");
        assertThat(documentVersion(documentId)).isEqualTo(versionBefore);
    }

    @Test
    @DisplayName("미리 본 결재선은 바로 상신했을 때 저장되는 1회차 결재선과 차례·부서·직책·결재자·자격이 같다.")
    void previewMatchesSubmittedApprovalLine() throws Exception {
        long documentId = draftDocument();

        MvcResult result = preview(drafterAccountId, documentId)
                .andExpect(status().isOk())
                .andReturn();
        List<Map<String, Object>> previewSteps = JsonPath.parse(result.getResponse().getContentAsString())
                .read("$.steps");
        List<List<Object>> previewed = previewSteps.stream()
                .map(step -> Arrays.asList(
                        step.get("step"),
                        step.get("stepDepartmentName"),
                        step.get("stepDutyName"),
                        step.get("approverName"),
                        step.get("approverType")))
                .toList();

        submit(documentId);

        List<List<Object>> submitted = jdbcTemplate.query("""
                        SELECT al.step, al.step_department_name, al.step_duty_name, e.employee_name, al.approver_type
                        FROM   approval_line AS al
                        JOIN   employee AS e
                        ON     e.employee_id = al.approver_employee_id
                        WHERE  al.document_id = ?
                        AND    al.submission_round = 1
                        ORDER BY al.step
                        """,
                (rs, rowNum) -> Arrays.asList(
                        rs.getInt("step"),
                        rs.getString("step_department_name"),
                        rs.getString("step_duty_name"),
                        rs.getString("employee_name"),
                        rs.getString("approver_type")),
                documentId);
        assertThat(previewed).isEqualTo(submitted);
    }

    @Test
    @DisplayName("기안자가 반려된 문서의 결재선을 미리 보면 다시 올리기 전에도 200과 두 칸을 돌려준다.")
    void drafterPreviewsRejectedDocument() throws Exception {
        long documentId = rejectedDocument();

        preview(drafterAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps.length()").value(2))
                .andExpect(jsonPath("$.steps[0].approverName").value("팀장A"));
    }

    @Test
    @DisplayName("기안자가 결재 중인 자기 문서의 결재선을 미리 보면 404와 DOCUMENT_NOT_FOUND를 돌려준다.")
    void inProgressDocumentHasNoPreview() throws Exception {
        long documentId = draftDocument();
        submit(documentId);

        preview(drafterAccountId, documentId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("기안자가 아닌 사원이 임시저장 문서의 결재선을 미리 보면 404와 DOCUMENT_NOT_FOUND를 돌려준다.")
    void otherEmployeeCannotPreview() throws Exception {
        long documentId = draftDocument();

        preview(teamHeadAccountId, documentId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("비상 계정이 결재선을 미리 보면 403과 DRAFTER_NOT_EMPLOYEE를 돌려준다.")
    void emergencyAccountCannotPreview() throws Exception {
        long documentId = draftDocument();

        preview(emergencyAccountId(), documentId)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("DRAFTER_NOT_EMPLOYEE"));
    }

    private long draftDocument() throws Exception {
        String body = """
                {"formId": %d, "title": "%s", "workingContent": {"body": "%s"}, "urgent": false}"""
                .formatted(formId, DRAFT_TITLE, DRAFT_BODY);
        MvcResult result = mockMvc.perform(post("/api/documents")
                        .with(csrf())
                        .with(authentication(loggedIn(drafterAccountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.parse(result.getResponse().getContentAsString()).read("$.documentId", Long.class);
    }

    private void submit(long documentId) throws Exception {
        mockMvc.perform(post("/api/documents/" + documentId + "/submit")
                        .with(csrf())
                        .with(authentication(loggedIn(drafterAccountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": %d}".formatted(documentVersion(documentId))))
                .andExpect(status().isOk());
    }

    private long rejectedDocument() throws Exception {
        long documentId = draftDocument();
        submit(documentId);
        mockMvc.perform(post("/api/documents/" + documentId + "/reject")
                        .with(csrf())
                        .with(authentication(loggedIn(teamHeadAccountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"submissionRound": 1, "opinion": "%s"}""".formatted(REJECTION_REASON)))
                .andExpect(status().isOk());
        return documentId;
    }

    private ResultActions preview(long accountId, long documentId) throws Exception {
        return mockMvc.perform(get("/api/documents/" + documentId + "/approval-line-preview")
                .with(authentication(loggedIn(accountId))));
    }

    private int documentVersion(long documentId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT version FROM document WHERE document_id = ?", Integer.class, documentId));
    }

    private String documentStatus(long documentId) {
        return jdbcTemplate.queryForObject(
                "SELECT document_status FROM document WHERE document_id = ?", String.class, documentId);
    }

    private int approvalLineCount(long documentId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM approval_line WHERE document_id = ?", Integer.class, documentId));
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

    private long emergencyAccountId() {
        return jdbcTemplate.queryForObject(
                "SELECT account_id FROM account WHERE account_type = 'EMERGENCY'", Long.class);
    }

    private long findFirstRegularAccountId() {
        return jdbcTemplate.queryForObject(
                "SELECT MIN(account_id) FROM account WHERE account_type = 'REGULAR'", Long.class);
    }
}
