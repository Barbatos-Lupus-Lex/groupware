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
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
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
public class DocumentDraftReadControllerTest {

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
    private long drafterAccountId;
    private long teamHeadAccountId;

    @Autowired
    DocumentDraftReadControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate, Clock clock) {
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
    @DisplayName("기안자가 임시저장 문서의 작업본을 읽으면 200과 저장한 제목·본문·version·양식을 돌려주고, 열람 기록은 남기지 않으며, 같은 문서의 문서 보기는 editable이 true다.")
    void drafterReadsDraft() throws Exception {
        long documentId = draftDocument();

        readDraft(drafterAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(documentId))
                .andExpect(jsonPath("$.documentStatus").value("DRAFT"))
                .andExpect(jsonPath("$.formId").value(formId))
                .andExpect(jsonPath("$.formName").value(formName(documentId)))
                .andExpect(jsonPath("$.title").value(DRAFT_TITLE))
                .andExpect(jsonPath("$.workingContent.body").value(DRAFT_BODY))
                .andExpect(jsonPath("$.urgent").value(false))
                .andExpect(jsonPath("$.version").value(documentVersion(documentId)))
                .andExpect(jsonPath("$.submissionRound").value(nullValue()))
                .andExpect(jsonPath("$.workingSavedAt").isNotEmpty());

        assertThat(viewLogCount(documentId)).isZero();
        mockMvc.perform(get("/api/documents/" + documentId)
                        .with(authentication(loggedIn(drafterAccountId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewer.editable").value(true));
    }

    @Test
    @DisplayName("기안자가 반려된 문서의 작업본을 읽으면 200과 반려(REJECTED)·1회차, 상신했던 본문을 돌려준다.")
    void drafterReadsRejectedDocument() throws Exception {
        long documentId = rejectedDocument();

        readDraft(drafterAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentStatus").value("REJECTED"))
                .andExpect(jsonPath("$.submissionRound").value(1))
                .andExpect(jsonPath("$.workingContent.body").value(DRAFT_BODY))
                .andExpect(jsonPath("$.version").value(documentVersion(documentId)));
    }

    @Test
    @DisplayName("기안자가 결재 중인 자기 문서의 작업본을 읽으면 404와 DOCUMENT_NOT_FOUND를 돌려준다.")
    void inProgressDocumentHasNoDraft() throws Exception {
        long documentId = submittedDocument();

        readDraft(drafterAccountId, documentId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("기안자가 아닌 사원이 임시저장 문서의 작업본을 읽으면 404와 DOCUMENT_NOT_FOUND를 돌려준다.")
    void otherEmployeeCannotReadDraft() throws Exception {
        long documentId = draftDocument();

        readDraft(teamHeadAccountId, documentId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("비상 계정이 작업본을 읽으면 고치기와 같이 403과 DRAFTER_NOT_EMPLOYEE를 돌려준다.")
    void emergencyAccountCannotReadDraft() throws Exception {
        long documentId = draftDocument();

        readDraft(emergencyAccountId(), documentId)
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

    private long submittedDocument() throws Exception {
        long documentId = draftDocument();
        mockMvc.perform(post("/api/documents/" + documentId + "/submit")
                        .with(csrf())
                        .with(authentication(loggedIn(drafterAccountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": %d}".formatted(documentVersion(documentId))))
                .andExpect(status().isOk());
        return documentId;
    }

    private long rejectedDocument() throws Exception {
        long documentId = submittedDocument();
        mockMvc.perform(post("/api/documents/" + documentId + "/reject")
                        .with(csrf())
                        .with(authentication(loggedIn(teamHeadAccountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"submissionRound": 1, "opinion": "%s"}""".formatted(REJECTION_REASON)))
                .andExpect(status().isOk());
        return documentId;
    }

    private ResultActions readDraft(long accountId, long documentId) throws Exception {
        return mockMvc.perform(get("/api/documents/" + documentId + "/draft")
                .with(authentication(loggedIn(accountId))));
    }

    private int documentVersion(long documentId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT version FROM document WHERE document_id = ?", Integer.class, documentId));
    }

    private String formName(long documentId) {
        return jdbcTemplate.queryForObject("""
                SELECT fv.form_name
                FROM   document AS d
                JOIN   form_version AS fv
                ON     fv.form_version_id = d.form_version_id
                WHERE  d.document_id = ?
                """, String.class, documentId);
    }

    private int viewLogCount(long documentId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM document_view_log WHERE document_id = ?", Integer.class, documentId));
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
