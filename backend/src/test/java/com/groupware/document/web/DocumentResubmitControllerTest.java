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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@AutoConfigureMockMvc
public class DocumentResubmitControllerTest {

    private static final long LOGIN_HISTORY_ID = 4321L;
    private static final String NO_LOGIN_PASSWORD_HASH = "NO-LOGIN-TEST-ACCOUNT";
    private static final String DRAFT_BODY = "휴가를 신청합니다.";
    private static final String REJECTION_REASON = "예산 근거를 붙여 주세요";
    private static final String EDITED_BODY = "예산 근거를 붙여 다시 신청합니다.";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    private long firstRegularAccountId;
    private long formId;
    private OrganizationFixture organization;
    private long drafterAccountId;
    private long teamHeadAccountId;

    @Autowired
    DocumentResubmitControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate, Clock clock) {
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
    @DisplayName("팀장이 반려한 문서를 기안자가 고쳐 재상신하면 200과 결재 중(IN_PROGRESS)·2회차를 돌려주고, 고친 본문이 2회차 확정본이 되며, 재상신 이력이 남고, 2회차는 팀장 칸부터 다시 시작한다.")
    void drafterEditsAndResubmitsRejectedDocument() throws Exception {
        long documentId = rejectedDocument();
        int editedVersion = editRejected(documentId);

        resubmit(drafterAccountId, documentId, versionJson(editedVersion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(documentId))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.submissionRound").value(2));

        assertThat(secondRoundBody(documentId)).isEqualTo(EDITED_BODY);
        assertThat(historyCount(documentId, 2, "RESUBMITTED")).isEqualTo(1);
        assertThat(lineStatus(documentId, 2, 1)).isEqualTo("CURRENT");
        assertThat(lineStatus(documentId, 2, 2)).isEqualTo("WAITING");
        assertThat(lineStatus(documentId, 1, 1)).isEqualTo("REJECTED");
    }

    @Test
    @DisplayName("재상신한 뒤 팀장이 옛 화면의 1회차로 승인하면 409와 DOCUMENT_RESUBMITTED를 돌려주고, 2회차로 승인하면 200이다.")
    void approvalOnFirstRoundAfterResubmissionReturnsResubmitted() throws Exception {
        long documentId = rejectedDocument();
        resubmit(drafterAccountId, documentId, versionJson(documentVersion(documentId)))
                .andExpect(status().isOk());

        approve(teamHeadAccountId, documentId, 1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_RESUBMITTED"));
        approve(teamHeadAccountId, documentId, 2)
                .andExpect(status().isOk());

        assertThat(lineStatus(documentId, 2, 1)).isEqualTo("APPROVED");
    }

    @Test
    @DisplayName("반려된 문서를 기안자가 열면 viewer.editable이 true이고, 반려한 팀장이 열면 false다.")
    void onlyDrafterSeesRejectedDocumentAsEditable() throws Exception {
        long documentId = rejectedDocument();

        view(drafterAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentStatus").value("REJECTED"))
                .andExpect(jsonPath("$.viewer.editable").value(true));
        view(teamHeadAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewer.editable").value(false));
    }

    @Test
    @DisplayName("결재 중인 문서를 재상신하면 409와 DOCUMENT_NOT_REJECTED를 돌려주고, 2회차는 생기지 않는다.")
    void inProgressDocumentCannotBeResubmitted() throws Exception {
        long documentId = submittedDocument();

        resubmit(drafterAccountId, documentId, versionJson(documentVersion(documentId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_REJECTED"));

        assertThat(historyCount(documentId, 2, "RESUBMITTED")).isZero();
    }

    @Test
    @DisplayName("반려된 문서를 재상신이 아니라 상신(submit)으로 올리면 409와 DOCUMENT_NOT_DRAFT를 돌려준다.")
    void rejectedDocumentCannotBeSubmitted() throws Exception {
        long documentId = rejectedDocument();

        mockMvc.perform(post("/api/documents/" + documentId + "/submit")
                        .with(csrf())
                        .with(authentication(loggedIn(drafterAccountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(versionJson(documentVersion(documentId))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_DRAFT"));
    }

    @Test
    @DisplayName("반려한 팀장이 재상신을 부르면 기안자가 아니므로 404와 DOCUMENT_NOT_FOUND를 돌려준다.")
    void teamHeadCannotResubmit() throws Exception {
        long documentId = rejectedDocument();

        resubmit(teamHeadAccountId, documentId, versionJson(documentVersion(documentId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("반려된 문서를 연 뒤 다른 곳에서 먼저 고쳤으면(옛 version) 409와 DOCUMENT_VERSION_CONFLICT를 돌려준다.")
    void staleVersionReturnsConflict() throws Exception {
        long documentId = rejectedDocument();
        int openedVersion = documentVersion(documentId);
        editRejected(documentId);

        resubmit(drafterAccountId, documentId, versionJson(openedVersion))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_VERSION_CONFLICT"));
    }

    @Test
    @DisplayName("재상신 요청에 version이 빠지면 400과 INVALID_REQUEST를 돌려준다.")
    void missingVersionReturnsBadRequest() throws Exception {
        long documentId = rejectedDocument();

        resubmit(drafterAccountId, documentId, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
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
                        .content(versionJson(0)))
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

    private int editRejected(long documentId) throws Exception {
        String body = """
                {"title": "휴가 신청", "workingContent": {"body": "%s"}, "urgent": false, "version": %d}"""
                .formatted(EDITED_BODY, documentVersion(documentId));
        MvcResult result = mockMvc.perform(put("/api/documents/" + documentId)
                        .with(csrf())
                        .with(authentication(loggedIn(drafterAccountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.parse(result.getResponse().getContentAsString()).read("$.version", Integer.class);
    }

    private ResultActions resubmit(long accountId, long documentId, String body) throws Exception {
        return mockMvc.perform(post("/api/documents/" + documentId + "/resubmit")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions approve(long accountId, long documentId, int submissionRound) throws Exception {
        return mockMvc.perform(post("/api/documents/" + documentId + "/approve")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"submissionRound\": %d}".formatted(submissionRound)));
    }

    private ResultActions view(long accountId, long documentId) throws Exception {
        return mockMvc.perform(get("/api/documents/" + documentId)
                .with(authentication(loggedIn(accountId))));
    }

    private String versionJson(int version) {
        return "{\"version\": %d}".formatted(version);
    }

    private int documentVersion(long documentId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT version FROM document WHERE document_id = ?", Integer.class, documentId));
    }

    private String secondRoundBody(long documentId) {
        return jdbcTemplate.queryForObject("""
                SELECT content->>'$.body' FROM document_version
                WHERE  document_id = ? AND submission_round = 2
                """, String.class, documentId);
    }

    private String lineStatus(long documentId, int submissionRound, int step) {
        return jdbcTemplate.queryForObject("""
                SELECT approval_line_status FROM approval_line
                WHERE  document_id = ? AND submission_round = ? AND step = ?
                """, String.class, documentId, submissionRound, step);
    }

    private int historyCount(long documentId, int submissionRound, String eventType) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM document_history
                WHERE  document_id = ? AND submission_round = ? AND document_event_type = ?
                """, Integer.class, documentId, submissionRound, eventType));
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
}
