package com.groupware.document.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.form.FormFixture;
import com.groupware.form.RuleConditionType;
import com.groupware.numbering.NumberingService;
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
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@AutoConfigureMockMvc
public class DocumentApproveControllerTest {

    private static final long LOGIN_HISTORY_ID = 4321L;
    private static final String NO_LOGIN_PASSWORD_HASH = "NO-LOGIN-TEST-ACCOUNT";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;
    private final DataSource dataSource;

    @MockitoSpyBean
    private NumberingService numberingService;

    private long firstRegularAccountId;
    private FormFixture form;
    private long formId;
    private OrganizationFixture organization;
    private FixtureGrade grade;
    private FixtureDepartment office;
    private FixtureDepartment team;
    private long teamHeadId;
    private long officeHeadId;
    private long proxyId;
    private long drafterAccountId;
    private long teamHeadAccountId;
    private long officeHeadAccountId;
    private long proxyAccountId;

    @Autowired
    DocumentApproveControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate, Clock clock, DataSource dataSource) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
        this.dataSource = dataSource;
    }

    @BeforeEach
    void setUp() {
        firstRegularAccountId = findFirstRegularAccountId();
        LocalDate today = LocalDate.now(clock);

        form = FormFixture.prepare(jdbcTemplate, firstRegularAccountId, clock);
        formId = form.activeForm();
        form.formVersion(formId, 1);
        form.approvalRule(formId, RuleConditionType.NONE, null, null, DepartmentType.OFFICE, today, null);

        organization = OrganizationFixture.prepare(jdbcTemplate, firstRegularAccountId, clock, today, today);
        grade = organization.grade();
        office = organization.department("실", DepartmentType.OFFICE, organization.companyId());
        team = organization.department("팀", DepartmentType.TEAM, office.id());

        officeHeadId = organization.employee("실장B", office.id(), grade.id());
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
    @DisplayName("지금 차례인 팀장이 승인하면 200과 진행 중 상태를 돌려주고, 팀장 칸은 본인 승인으로, 실장 칸은 지금 차례로 저장되며 이력에 이 로그인이 남는다.")
    void teamHeadApprovesAndTurnMovesToOfficeHead() throws Exception {
        long documentId = submittedDocument();

        approve(teamHeadAccountId, documentId, approveJson(1, "확인했습니다"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.submissionRound").value(1))
                .andExpect(jsonPath("$.documentNo").doesNotExist());

        Map<String, Object> first = line(documentId, 1);
        assertThat(first.get("approval_line_status")).isEqualTo("APPROVED");
        assertThat(first.get("approver_employee_id")).isEqualTo(teamHeadId);
        assertThat(first.get("actual_approver_employee_id")).isEqualTo(teamHeadId);
        assertThat(first.get("approval_process_type")).isEqualTo("SELF");
        assertThat(first.get("opinion")).isEqualTo("확인했습니다");
        assertThat(first.get("signer_name")).isEqualTo("팀장A");
        assertThat(line(documentId, 2).get("approval_line_status")).isEqualTo("CURRENT");
        Long sessionLoginHistoryId = jdbcTemplate.queryForObject("""
                SELECT session_login_history_id
                FROM   document_history
                WHERE  document_id = ?
                AND    document_event_type = 'APPROVED'
                """, Long.class, documentId);
        assertThat(sessionLoginHistoryId).isEqualTo(LOGIN_HISTORY_ID);
    }

    @Test
    @DisplayName("팀장의 대결자가 승인하면 칸의 결재자는 팀장 그대로이고, 실제 처리자는 대결자, 처리 유형은 대결(PROXY)로 저장된다.")
    void proxyApprovalIsSavedAsProxy() throws Exception {
        long documentId = submittedDocument();
        LocalDateTime startAt = LocalDateTime.now(clock);
        organization.proxy(teamHeadId, proxyId, startAt, startAt.plusDays(1), null);

        approve(proxyAccountId, documentId, approveJson(1, null))
                .andExpect(status().isOk());

        Map<String, Object> first = line(documentId, 1);
        assertThat(first.get("approver_employee_id")).isEqualTo(teamHeadId);
        assertThat(first.get("actual_approver_employee_id")).isEqualTo(proxyId);
        assertThat(first.get("approval_process_type")).isEqualTo("PROXY");
        assertThat(first.get("signer_name")).isEqualTo("대결자D");
    }

    @Test
    @DisplayName("의견 칸을 공백만 넣어 보내면 의견 없이 승인되고, 1000자를 넘으면 400과 INVALID_REQUEST를 돌려준다.")
    void blankOpinionIsSavedAsNullAndTooLongOpinionIsRejected() throws Exception {
        long documentId = submittedDocument();

        approve(teamHeadAccountId, documentId, """
                {"submissionRound": 1, "opinion": "%s"}""".formatted("가".repeat(1001)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        approve(teamHeadAccountId, documentId, approveJson(1, "   "))
                .andExpect(status().isOk());

        assertThat(line(documentId, 1).get("opinion")).isNull();
    }

    @Test
    @DisplayName("승인 요청에 회차가 빠지면 400과 INVALID_REQUEST를 돌려준다.")
    void missingSubmissionRoundReturnsBadRequest() throws Exception {
        long documentId = submittedDocument();

        approve(teamHeadAccountId, documentId, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("팀장이 본 회차와 지금 회차가 다르면 409와 DOCUMENT_RESUBMITTED를 돌려준다.")
    void staleRoundReturnsResubmitted() throws Exception {
        long documentId = submittedDocument();

        approve(teamHeadAccountId, documentId, approveJson(2, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_RESUBMITTED"));
    }

    @Test
    @DisplayName("아직 차례가 오지 않은 실장이 승인하면 409와 NOT_APPROVAL_TURN을 돌려준다.")
    void officeHeadBeforeTurnReturnsConflict() throws Exception {
        long documentId = submittedDocument();

        approve(officeHeadAccountId, documentId, approveJson(1, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NOT_APPROVAL_TURN"));
    }

    @Test
    @DisplayName("결재선과 관계없는 사원이 승인하면 404와 DOCUMENT_NOT_FOUND를 돌려준다.")
    void unrelatedEmployeeReturnsNotFound() throws Exception {
        long documentId = submittedDocument();

        approve(firstRegularAccountId, documentId, approveJson(1, null))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("사원이 아닌 비상 계정이 승인하면 403과 APPROVER_NOT_EMPLOYEE를 돌려준다.")
    void emergencyAccountReturnsForbidden() throws Exception {
        long documentId = submittedDocument();

        approve(findEmergencyAccountId(), documentId, approveJson(1, null))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("APPROVER_NOT_EMPLOYEE"));
    }

    @Test
    @DisplayName("마지막 칸인 실장이 승인하면 200과 COMPLETED, '관리 부서 이름-연도-일련번호' 문서 번호를 돌려주고, 문서 완료와 완료 이력이 저장된다.")
    void officeHeadFinalApprovalCompletesDocument() throws Exception {
        long documentId = submittedDocument();
        approve(teamHeadAccountId, documentId, approveJson(1, null))
                .andExpect(status().isOk());
        String expectedDocumentNo = team.name() + "-" + LocalDate.now(clock).getYear() + "-0001";

        approve(officeHeadAccountId, documentId, approveJson(1, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.documentNo").value(expectedDocumentNo));

        Map<String, Object> document = jdbcTemplate.queryForMap(
                "SELECT document_status, document_no FROM document WHERE document_id = ?", documentId);
        assertThat(document.get("document_status")).isEqualTo("COMPLETED");
        assertThat(document.get("document_no")).isEqualTo(expectedDocumentNo);
        assertThat(line(documentId, 2).get("approval_line_status")).isEqualTo("APPROVED");
        assertThat(finalApprovedHistoryCount(documentId)).isEqualTo(1);
    }

    @Test
    @DisplayName("부서장이 없는 팀의 기안자가 팀 전결 양식을 상신하면 본인 칸 하나뿐이고, 그 칸을 승인하면 바로 COMPLETED와 문서 번호를 돌려준다.")
    void drafterAloneCompletesDocument() throws Exception {
        long soloFormId = form.activeForm();
        form.formVersion(soloFormId, 1);
        form.approvalRule(soloFormId, RuleConditionType.NONE, null, null, DepartmentType.TEAM,
                LocalDate.now(clock), null);
        FixtureDepartment soloTeam = organization.department("단독팀", DepartmentType.TEAM, organization.companyId());
        long soloDrafterAccountId = insertAccount(organization.employee("단독기안자E", soloTeam.id(), grade.id()));
        long documentId = submittedDocument(soloDrafterAccountId, soloFormId);
        String expectedDocumentNo = soloTeam.name() + "-" + LocalDate.now(clock).getYear() + "-0001";

        approve(soloDrafterAccountId, documentId, approveJson(1, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.documentNo").value(expectedDocumentNo));

        assertThat(line(documentId, 1).get("approval_process_type")).isEqualTo("SELF");
        assertThat(finalApprovedHistoryCount(documentId)).isEqualTo(1);
    }

    @Test
    @DisplayName("채번 레코드를 준비한 뒤 문서를 잠그기 전에 관리 부서가 바뀌어 레코드가 없으면 409와 DOCUMENT_MANAGING_DEPARTMENT_CHANGED를 돌려주고, 문서는 결재 중으로 남는다.")
    void managingDepartmentChangedAfterPreparationReturnsConflict() throws Exception {
        long documentId = submittedDocument();
        approve(teamHeadAccountId, documentId, approveJson(1, null))
                .andExpect(status().isOk());
        FixtureDepartment movedTeam = organization.department("옮긴팀", DepartmentType.TEAM, office.id());
        doAnswer(invocation -> {
            invocation.callRealMethod();
            jdbcTemplate.update("UPDATE document SET managing_department_id = ? WHERE document_id = ?",
                    movedTeam.id(), documentId);
            return null;
        }).when(numberingService).prepare(any());

        approve(officeHeadAccountId, documentId, approveJson(1, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_MANAGING_DEPARTMENT_CHANGED"));

        assertThat(jdbcTemplate.queryForObject("SELECT document_status FROM document WHERE document_id = ?",
                String.class, documentId)).isEqualTo("IN_PROGRESS");
        assertThat(finalApprovedHistoryCount(documentId)).isZero();
    }

    @Test
    @DisplayName("승인 주소에 GET으로 요청하면 처리하지 않은 예외의 500이 아니라 405와 Allow 헤더를 돌려준다.")
    void getOnApproveReturnsMethodNotAllowed() throws Exception {
        mockMvc.perform(get("/api/documents/1/approve")
                        .with(authentication(loggedIn(teamHeadAccountId))))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", containsString("POST")))
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("[데이터를 커밋해 남김] 다른 연결이 채번 레코드를 잡고 있으면 마지막 승인은 락 대기 초과로 409와 TRY_AGAIN_LATER를 돌려주고, 문서는 결재 중으로 남는다.")
    void lockWaitTimeoutOnNumberingReturnsTryAgainLater() throws Exception {
        long documentId = submittedDocument();
        approve(teamHeadAccountId, documentId, approveJson(1, null))
                .andExpect(status().isOk());
        int periodYear = LocalDate.now(clock).getYear();

        MvcResult result;
        try (Connection holder = dataSource.getConnection()) {
            holder.setAutoCommit(false);
            try {
                lockNumbering(holder, team.id(), periodYear);
                result = approve(officeHeadAccountId, documentId, approveJson(1, null))
                        .andExpect(status().isConflict())
                        .andExpect(jsonPath("$.code").value("TRY_AGAIN_LATER"))
                        .andReturn();
            } finally {
                holder.rollback();
            }
        }

        assertThat(result.getResolvedException()).isInstanceOf(PessimisticLockingFailureException.class);
        assertThat(jdbcTemplate.queryForObject("SELECT document_status FROM document WHERE document_id = ?",
                String.class, documentId)).isEqualTo("IN_PROGRESS");
        assertThat(line(documentId, 2).get("approval_line_status")).isEqualTo("CURRENT");
        assertThat(finalApprovedHistoryCount(documentId)).isZero();
        assertThat(nextNumberOf(team.id(), periodYear)).isEqualTo(1);
    }

    private long submittedDocument() throws Exception {
        return submittedDocument(drafterAccountId, formId);
    }

    private long submittedDocument(long accountId, long documentFormId) throws Exception {
        String body = """
                {"formId": %d, "title": "휴가 신청", "workingContent": {"body": "휴가를 신청합니다."}, "urgent": false}"""
                .formatted(documentFormId);
        MvcResult result = mockMvc.perform(post("/api/documents")
                        .with(csrf())
                        .with(authentication(loggedIn(accountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        long documentId = JsonPath.parse(result.getResponse().getContentAsString())
                .read("$.documentId", Long.class);
        mockMvc.perform(post("/api/documents/" + documentId + "/submit")
                        .with(csrf())
                        .with(authentication(loggedIn(accountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": 0}"))
                .andExpect(status().isOk());
        return documentId;
    }

    private ResultActions approve(long accountId, long documentId, String body) throws Exception {
        return mockMvc.perform(post("/api/documents/" + documentId + "/approve")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String approveJson(int submissionRound, String opinion) {
        if (opinion == null) {
            return """
                    {"submissionRound": %d}""".formatted(submissionRound);
        }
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

    private int finalApprovedHistoryCount(long documentId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM document_history
                WHERE  document_id = ? AND document_event_type = 'FINAL_APPROVED'
                """, Integer.class, documentId));
    }

    private void lockNumbering(Connection holder, long scopeId, int periodYear) throws SQLException {
        try (PreparedStatement statement = holder.prepareStatement("""
                SELECT next_number
                FROM   numbering
                WHERE  numbering_type = 'DOCUMENT_REGISTRATION' AND scope_id = ? AND period_year = ?
                FOR UPDATE
                """)) {
            statement.setLong(1, scopeId);
            statement.setInt(2, periodYear);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertThat(resultSet.next()).isTrue();
            }
        }
    }

    private int nextNumberOf(long scopeId, int periodYear) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject("""
                SELECT next_number FROM numbering
                WHERE  numbering_type = 'DOCUMENT_REGISTRATION' AND scope_id = ? AND period_year = ?
                """, Integer.class, scopeId, periodYear));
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
