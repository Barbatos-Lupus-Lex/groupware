package com.groupware.document.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.common.ErrorCode;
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
import static org.hamcrest.Matchers.startsWith;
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
public class DocumentViewControllerTest {

    private static final long LOGIN_HISTORY_ID = 4321L;
    private static final String NO_LOGIN_PASSWORD_HASH = "NO-LOGIN-TEST-ACCOUNT";
    private static final String DRAFT_BODY = "휴가를 신청합니다.";
    private static final String REJECTION_REASON = "예산 근거를 붙여 주세요";
    private static final String APPROVER_PROXY_OVERLAP_NOTICE =
            "이 결재의 대결 배정이 겹쳐 있어 대결자가 처리할 수 없습니다. 관리자에게 알려 주세요.";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    private long firstRegularAccountId;
    private long formId;
    private OrganizationFixture organization;
    private long teamHeadId;
    private long proxyId;
    private long secondProxyId;
    private long drafterAccountId;
    private long teamHeadAccountId;
    private long officeHeadAccountId;
    private long proxyAccountId;

    @Autowired
    DocumentViewControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate, Clock clock) {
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
        secondProxyId = organization.employee("대결자E", team.id(), grade.id());

        drafterAccountId = insertAccount(drafterId);
        teamHeadAccountId = insertAccount(teamHeadId);
        officeHeadAccountId = insertAccount(officeHeadId);
        proxyAccountId = insertAccount(proxyId);
    }

    @Test
    @DisplayName("기안자가 상신한 문서를 열면 200과 머리글, 확정본 본문, 회차별 결재선을 돌려주고, 기안자 근거로 열람 기록이 한 건 남는다.")
    void drafterViewsSubmittedDocumentAndViewIsLogged() throws Exception {
        long documentId = submittedDocument();

        view(drafterAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId").value(documentId))
                .andExpect(jsonPath("$.documentStatus").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.title").value("휴가 신청"))
                .andExpect(jsonPath("$.body").value(DRAFT_BODY))
                .andExpect(jsonPath("$.submissionRound").value(1))
                .andExpect(jsonPath("$.drafter.name").value("기안자C"))
                .andExpect(jsonPath("$.drafter.departmentName").value(startsWith("팀 ")))
                .andExpect(jsonPath("$.rounds[0].submissionRound").value(1))
                .andExpect(jsonPath("$.rounds[0].lines[0].approvalLineStatus").value("CURRENT"))
                .andExpect(jsonPath("$.rounds[0].lines[0].approverName").value("팀장A"))
                .andExpect(jsonPath("$.rounds[0].lines[1].approvalLineStatus").value("WAITING"))
                .andExpect(jsonPath("$.rounds[0].lines[1].approverName").value("실장B"))
                .andExpect(jsonPath("$.viewer.accessBasis").value("DRAFTER"))
                .andExpect(jsonPath("$.viewer.availability").value("NONE"));

        List<Map<String, Object>> logs = viewLogs(documentId);
        assertThat(logs).hasSize(1);
        assertThat(logs.getFirst().get("submission_round")).isEqualTo(1);
        assertThat(logs.getFirst().get("access_basis_type")).isEqualTo("DRAFTER");
        assertThat(logs.getFirst().get("created_by")).isEqualTo(drafterAccountId);
    }

    @Test
    @DisplayName("지금 차례인 팀장은 결재선 근거와 본인 처리(SELF)를, 차례를 기다리는 실장은 결재선 근거와 처리 없음(NONE)을 받는다.")
    void currentApproverGetsSelfAndWaitingApproverGetsNone() throws Exception {
        long documentId = submittedDocument();

        view(teamHeadAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewer.accessBasis").value("APPROVAL_LINE"))
                .andExpect(jsonPath("$.viewer.availability").value("SELF"));
        view(officeHeadAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewer.accessBasis").value("APPROVAL_LINE"))
                .andExpect(jsonPath("$.viewer.availability").value("NONE"));
    }

    @Test
    @DisplayName("팀장의 대결자가 열면 대결 근거(PROXY)와 대결 처리(PROXY)를 받는다.")
    void proxyGetsProxyAvailability() throws Exception {
        long documentId = submittedDocument();
        LocalDateTime startAt = LocalDateTime.now(clock);
        organization.proxy(teamHeadId, proxyId, startAt, startAt.plusDays(1), null);

        view(proxyAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewer.accessBasis").value("PROXY"))
                .andExpect(jsonPath("$.viewer.availability").value("PROXY"));
    }

    @Test
    @DisplayName("팀장의 대결자가 승인한 결재 단계에는 처리한 대결자의 서명과 원래 결재자인 팀장의 이름이 함께 온다.")
    void proxyApprovedLineShowsSignerAndOriginalApprover() throws Exception {
        long documentId = submittedDocument();
        LocalDateTime startAt = LocalDateTime.now(clock);
        organization.proxy(teamHeadId, proxyId, startAt, startAt.plusDays(1), null);
        approve(proxyAccountId, documentId)
                .andExpect(status().isOk());

        view(drafterAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rounds[0].lines[0].approvalLineStatus").value("APPROVED"))
                .andExpect(jsonPath("$.rounds[0].lines[0].approvalProcessType").value("PROXY"))
                .andExpect(jsonPath("$.rounds[0].lines[0].signer.name").value("대결자D"))
                .andExpect(jsonPath("$.rounds[0].lines[0].approverName").value("팀장A"));
    }

    @Test
    @DisplayName("팀장의 대결 배정이 둘 겹치면 팀장은 겹침 안내와 함께 본인 처리를, 대결자는 처리할 수 없다는 안내를 받고 문서는 볼 수 있다.")
    void overlappedProxyAssignmentsShowNotices() throws Exception {
        long documentId = submittedDocument();
        LocalDateTime startAt = LocalDateTime.now(clock);
        organization.proxy(teamHeadId, proxyId, startAt, startAt.plusDays(1), null);
        organization.proxy(teamHeadId, secondProxyId, startAt, startAt.plusDays(1), null);

        view(teamHeadAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewer.availability").value("SELF_WITH_PROXY_OVERLAP"))
                .andExpect(jsonPath("$.viewer.notice").value(APPROVER_PROXY_OVERLAP_NOTICE));
        view(proxyAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewer.accessBasis").value("PROXY"))
                .andExpect(jsonPath("$.viewer.availability").value("PROXY_OVERLAPPED"))
                .andExpect(jsonPath("$.viewer.notice").value(ErrorCode.PROXY_ASSIGNMENT_OVERLAPPED.getMessage()));
    }

    @Test
    @DisplayName("같은 사람이 10분 안에 다시 열면 열람 기록이 늘지 않고, 다른 사람이 열면 한 건 더 남는다.")
    void reopeningWithinTenMinutesIsNotLoggedAgain() throws Exception {
        long documentId = submittedDocument();

        view(drafterAccountId, documentId).andExpect(status().isOk());
        view(drafterAccountId, documentId).andExpect(status().isOk());
        assertThat(viewLogs(documentId)).hasSize(1);

        view(teamHeadAccountId, documentId).andExpect(status().isOk());
        assertThat(viewLogs(documentId)).hasSize(2);
    }

    @Test
    @DisplayName("반려된 문서를 열면 확정본 본문과 함께, 반려한 칸의 서명·처리 방식·사유와 멈춘 칸을 보이고 할 수 있는 처리는 없다.")
    void rejectedDocumentShowsRejectedLine() throws Exception {
        long documentId = submittedDocument();
        reject(teamHeadAccountId, documentId).andExpect(status().isOk());

        view(teamHeadAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentStatus").value("REJECTED"))
                .andExpect(jsonPath("$.body").value(DRAFT_BODY))
                .andExpect(jsonPath("$.rounds[0].lines[0].approvalLineStatus").value("REJECTED"))
                .andExpect(jsonPath("$.rounds[0].lines[0].approvalProcessType").value("SELF"))
                .andExpect(jsonPath("$.rounds[0].lines[0].signer.name").value("팀장A"))
                .andExpect(jsonPath("$.rounds[0].lines[0].opinion").value(REJECTION_REASON))
                .andExpect(jsonPath("$.rounds[0].lines[1].approvalLineStatus").value("STOPPED"))
                .andExpect(jsonPath("$.viewer.accessBasis").value("APPROVAL_LINE"))
                .andExpect(jsonPath("$.viewer.availability").value("NONE"));
    }

    @Test
    @DisplayName("기안자는 아무도 승인하지 않은 동안 회수할 수 있다(withdrawable true)고 받고, 팀장이 승인한 뒤에는 false를 받으며, 결재자는 늘 false다.")
    void drafterIsWithdrawableUntilApproval() throws Exception {
        long documentId = submittedDocument();

        view(drafterAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewer.withdrawable").value(true));
        view(teamHeadAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewer.withdrawable").value(false));

        approve(teamHeadAccountId, documentId)
                .andExpect(status().isOk());

        view(drafterAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewer.withdrawable").value(false));
    }

    @Test
    @DisplayName("회수된 문서는 기안자가 열면 임시저장(DRAFT)과 확정본 본문, 회수할 수 없음을 받고, 그 회차의 팀장이 열면 404와 DOCUMENT_NOT_FOUND를 받는다.")
    void withdrawnDocumentIsVisibleOnlyToDrafter() throws Exception {
        long documentId = submittedDocument();
        withdraw(drafterAccountId, documentId)
                .andExpect(status().isOk());

        view(drafterAccountId, documentId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentStatus").value("DRAFT"))
                .andExpect(jsonPath("$.body").value(DRAFT_BODY))
                .andExpect(jsonPath("$.rounds[0].lines[0].approvalLineStatus").value("STOPPED"))
                .andExpect(jsonPath("$.viewer.withdrawable").value(false));
        view(teamHeadAccountId, documentId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));

        List<Map<String, Object>> logs = viewLogs(documentId);
        assertThat(logs).hasSize(1);
        assertThat(logs.getFirst().get("created_by")).isEqualTo(drafterAccountId);
    }

    @Test
    @DisplayName("관계없는 사원, 사원이 아닌 비상 계정, 없는 문서는 모두 404와 DOCUMENT_NOT_FOUND를 받고 열람 기록은 남지 않는다.")
    void unrelatedOrNonEmployeeOrUnknownDocumentReturnsNotFound() throws Exception {
        long documentId = submittedDocument();

        view(firstRegularAccountId, documentId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
        view(findEmergencyAccountId(), documentId)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
        view(drafterAccountId, Long.MAX_VALUE)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));

        assertThat(viewLogs(documentId)).isEmpty();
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

    private ResultActions view(long accountId, long documentId) throws Exception {
        return mockMvc.perform(get("/api/documents/" + documentId)
                .with(authentication(loggedIn(accountId))));
    }

    private ResultActions approve(long accountId, long documentId) throws Exception {
        return mockMvc.perform(post("/api/documents/" + documentId + "/approve")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"submissionRound\": 1}"));
    }

    private ResultActions withdraw(long accountId, long documentId) throws Exception {
        return mockMvc.perform(post("/api/documents/" + documentId + "/withdraw")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"submissionRound\": 1}"));
    }

    private ResultActions reject(long accountId, long documentId) throws Exception {
        return mockMvc.perform(post("/api/documents/" + documentId + "/reject")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"submissionRound": 1, "opinion": "%s"}""".formatted(REJECTION_REASON)));
    }

    private List<Map<String, Object>> viewLogs(long documentId) {
        return jdbcTemplate.queryForList("""
                SELECT submission_round, access_basis_type, created_by
                FROM   document_view_log
                WHERE  document_id = ?
                ORDER BY created_at
                """, documentId);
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
