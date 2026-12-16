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
import com.groupware.document.SavedApprovalLine;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@AutoConfigureMockMvc
public class DocumentSubmitControllerTest {

    private static final long LOGIN_HISTORY_ID = 4321L;
    private static final String NO_LOGIN_PASSWORD_HASH = "NO-LOGIN-TEST-ACCOUNT";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    private long firstRegularAccountId;
    private LocalDate today;
    private long formId;
    private long drafterAccountId;
    private long teamHeadId;
    private long officeHeadId;

    @Autowired
    DocumentSubmitControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate, Clock clock) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
    }

    @BeforeEach
    void setUp() {
        firstRegularAccountId = findFirstRegularAccountId();
        today = LocalDate.now(clock);

        FormFixture form = FormFixture.prepare(jdbcTemplate, firstRegularAccountId, clock);
        formId = form.activeForm();
        form.formVersion(formId, 1);
        form.approvalRule(formId, RuleConditionType.NONE, null, null, DepartmentType.OFFICE, today, null);

        OrganizationFixture organization = OrganizationFixture.prepare(
                jdbcTemplate, firstRegularAccountId, clock, today, today);
        FixtureGrade grade = organization.grade();
        FixtureDepartment office = organization.department("실", DepartmentType.OFFICE, organization.companyId());
        FixtureDepartment team = organization.department("팀", DepartmentType.TEAM, office.id());

        officeHeadId = organization.employee("실장B", office.id(), grade.id());
        organization.duty(officeHeadId, office.id(), DutyType.HEAD, today, null);
        teamHeadId = organization.employee("팀장A", team.id(), grade.id());
        organization.duty(teamHeadId, team.id(), DutyType.HEAD, today, null);
        long drafterId = organization.employee("기안자C", team.id(), grade.id());
        drafterAccountId = insertAccount(drafterId);
    }

    @Test
    @DisplayName("기안자가 임시저장 문서를 상신하면 200과 문서번호, 진행 중 상태, 회차 1을 돌려주고 문서를 진행 중으로 저장한다.")
    void submitReturnsInProgressFirstRound() throws Exception {
        long documentId = createDraft(drafterAccountId);

        MvcResult result = submit(drafterAccountId, documentId, versionJson(0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.submissionRound").value(1))
                .andReturn();

        Long respondedDocumentId = JsonPath.parse(result.getResponse().getContentAsString())
                .read("$.documentId", Long.class);
        String savedStatus = jdbcTemplate.queryForObject(
                "SELECT document_status FROM document WHERE document_id = ?", String.class, documentId);
        assertThat(respondedDocumentId).isEqualTo(documentId);
        assertThat(savedStatus).isEqualTo("IN_PROGRESS");
    }

    @Test
    @DisplayName("팀 사원이 실장 전결 양식을 상신하면 결재 칸이 팀장(지금 차례, 도착 시각 있음), 실장(대기, 도착 시각 없음) 순서로 저장된다.")
    void submitSavesCurrentAndWaitingSteps() throws Exception {
        long documentId = createDraft(drafterAccountId);

        submit(drafterAccountId, documentId, versionJson(0))
                .andExpect(status().isOk());

        List<SavedApprovalLine> lines = SavedApprovalLine.findAllByDocument(jdbcTemplate, documentId, 1);
        LocalDateTime lastSubmittedAt = jdbcTemplate.queryForObject(
                "SELECT last_submitted_at FROM document WHERE document_id = ?", LocalDateTime.class, documentId);
        assertThat(lines)
                .extracting(line -> line.step(), line -> line.stepDepartmentType(), line -> line.stepDutyName(),
                        line -> line.approvalLineStatus(), line -> line.approverEmployeeId(), line -> line.approverType())
                .containsExactly(
                        tuple(1, "TEAM", "팀장", "CURRENT", teamHeadId, "HEAD"),
                        tuple(2, "OFFICE", "실장", "WAITING", officeHeadId, "HEAD"));
        assertThat(lines.getFirst().arrivedAt()).isEqualTo(lastSubmittedAt);
        assertThat(lines.getLast().arrivedAt()).isNull();
    }

    @Test
    @DisplayName("상신하면 로그인 정보에 든 로그인 이력 번호가 처리 이력에 그대로 남는다.")
    void submitRecordsLoginHistoryIdOfSession() throws Exception {
        long documentId = createDraft(drafterAccountId);

        submit(drafterAccountId, documentId, versionJson(0))
                .andExpect(status().isOk());

        Long sessionLoginHistoryId = jdbcTemplate.queryForObject("""
                SELECT session_login_history_id
                FROM   document_history
                WHERE  document_id = ?
                AND    document_event_type = 'SUBMITTED'
                """, Long.class, documentId);
        assertThat(sessionLoginHistoryId).isEqualTo(LOGIN_HISTORY_ID);
    }

    @Test
    @DisplayName("상신 요청에 version이 빠지면 400과 INVALID_REQUEST를 돌려준다.")
    void missingVersionReturnsBadRequest() throws Exception {
        long documentId = createDraft(drafterAccountId);

        submit(drafterAccountId, documentId, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("다른 탭에서 먼저 저장해 문서 version이 오른 뒤 옛 version으로 상신하면 409와 DOCUMENT_VERSION_CONFLICT를 돌려준다.")
    void staleVersionReturnsConflict() throws Exception {
        long documentId = createDraft(drafterAccountId);
        jdbcTemplate.update("UPDATE document SET version = version + 1 WHERE document_id = ?", documentId);

        submit(drafterAccountId, documentId, versionJson(0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_VERSION_CONFLICT"));
    }

    @Test
    @DisplayName("상신 버튼을 두 번 눌러 같은 version으로 다시 상신하면 409와 DOCUMENT_NOT_DRAFT를 돌려준다.")
    void submittedDocumentCannotBeSubmittedAgain() throws Exception {
        long documentId = createDraft(drafterAccountId);
        submit(drafterAccountId, documentId, versionJson(0))
                .andExpect(status().isOk());

        submit(drafterAccountId, documentId, versionJson(0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_DRAFT"));
    }

    @Test
    @DisplayName("다른 사원이 남의 임시저장 문서를 상신하면 404와 DOCUMENT_NOT_FOUND를 돌려준다.")
    void otherEmployeeCannotSubmit() throws Exception {
        long documentId = createDraft(drafterAccountId);

        submit(firstRegularAccountId, documentId, versionJson(0))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("없는 문서를 상신하면 404와 DOCUMENT_NOT_FOUND를 돌려준다.")
    void missingDocumentReturnsNotFound() throws Exception {
        submit(drafterAccountId, Long.MAX_VALUE, versionJson(0))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("사원이 아닌 비상 계정이 상신하면 403과 DRAFTER_NOT_EMPLOYEE를 돌려준다.")
    void emergencyAccountCannotSubmit() throws Exception {
        long documentId = createDraft(drafterAccountId);

        submit(findEmergencyAccountId(), documentId, versionJson(0))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("DRAFTER_NOT_EMPLOYEE"));
    }

    @Test
    @DisplayName("임시저장한 뒤 관리자가 양식 사용을 멈췄으면 409와 FORM_NOT_SUBMITTABLE을 돌려준다.")
    void inactiveFormReturnsConflict() throws Exception {
        long documentId = createDraft(drafterAccountId);
        jdbcTemplate.update("UPDATE form SET active = 'N' WHERE form_id = ?", formId);

        submit(drafterAccountId, documentId, versionJson(0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("FORM_NOT_SUBMITTABLE"));
    }

    @Test
    @DisplayName("입사일이 아직 오지 않아 오늘 소속이 없는 사원이 상신하면 409와 APPROVAL_LINE_UNAVAILABLE을 돌려준다.")
    void employeeWithoutAffiliationCannotSubmit() throws Exception {
        OrganizationFixture futureOrganization = OrganizationFixture.prepare(
                jdbcTemplate, firstRegularAccountId, clock, today.plusDays(1), today);
        FixtureGrade grade = futureOrganization.grade();
        FixtureDepartment team = futureOrganization.department("입사예정팀", DepartmentType.TEAM, futureOrganization.companyId());
        long newcomerId = futureOrganization.employee("입사예정자D", team.id(), grade.id());
        long newcomerAccountId = insertAccount(newcomerId);
        long documentId = createDraft(newcomerAccountId);

        submit(newcomerAccountId, documentId, versionJson(0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("APPROVAL_LINE_UNAVAILABLE"));
    }

    private long createDraft(long accountId) throws Exception {
        String body = """
                {"formId": %d, "title": "휴가 신청", "workingContent": {"body": "휴가를 신청합니다."}, "urgent": false}"""
                .formatted(formId);
        MvcResult result = mockMvc.perform(post("/api/documents")
                        .with(csrf())
                        .with(authentication(loggedIn(accountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.parse(result.getResponse().getContentAsString())
                .read("$.documentId", Long.class);
    }

    private ResultActions submit(long accountId, long documentId, String body) throws Exception {
        return mockMvc.perform(post("/api/documents/" + documentId + "/submit")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String versionJson(int version) {
        return """
                {"version": %d}""".formatted(version);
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
