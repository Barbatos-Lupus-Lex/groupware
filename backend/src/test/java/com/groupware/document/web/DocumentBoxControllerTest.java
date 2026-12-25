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
public class DocumentBoxControllerTest {

    private static final long LOGIN_HISTORY_ID = 4321L;
    private static final String NO_LOGIN_PASSWORD_HASH = "NO-LOGIN-TEST-ACCOUNT";
    private static final String PENDING = "/api/approvals/pending";
    private static final String MINE = "/api/documents/mine";
    private static final String SUMMARY = "/api/documents/mine/summary";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    private long firstRegularAccountId;
    private long formId;
    private OrganizationFixture organization;
    private long teamHeadId;
    private long drafterId;
    private long proxyId;
    private long drafterAccountId;
    private long teamHeadAccountId;
    private long officeHeadAccountId;
    private long proxyAccountId;

    @Autowired
    DocumentBoxControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate, Clock clock) {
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
        drafterId = organization.employee("기안자C", team.id(), grade.id());
        proxyId = organization.employee("대결자D", team.id(), grade.id());

        drafterAccountId = insertAccount(drafterId);
        teamHeadAccountId = insertAccount(teamHeadId);
        officeHeadAccountId = insertAccount(officeHeadId);
        proxyAccountId = insertAccount(proxyId);
    }

    @Test
    @DisplayName("상신한 문서는 지금 차례인 팀장의 결재할 문서에만 보이고, 차례를 기다리는 실장에게는 보이지 않는다.")
    void pendingShowsOnlyCurrentApprover() throws Exception {
        long documentId = submittedDocument("휴가 신청");

        list(teamHeadAccountId, PENDING)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(1))
                .andExpect(jsonPath("$.items[0].documentId").value(documentId))
                .andExpect(jsonPath("$.items[0].title").value("휴가 신청"))
                .andExpect(jsonPath("$.items[0].drafterName").value("기안자C"))
                .andExpect(jsonPath("$.items[0].submissionRound").value(1))
                .andExpect(jsonPath("$.items[0].waitingDays").value(0))
                .andExpect(jsonPath("$.items[0].delayed").value(false))
                .andExpect(jsonPath("$.items[0].originalApproverName").value(nullValue()));
        list(officeHeadAccountId, PENDING)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(0));
    }

    @Test
    @DisplayName("팀장이 승인하면 문서는 팀장의 결재할 문서에서 빠지고 실장의 결재할 문서로 옮겨 간다.")
    void approvalMovesDocumentToNextApprover() throws Exception {
        long documentId = submittedDocument("휴가 신청");

        approve(teamHeadAccountId, documentId).andExpect(status().isOk());

        list(teamHeadAccountId, PENDING)
                .andExpect(jsonPath("$.totalCount").value(0));
        list(officeHeadAccountId, PENDING)
                .andExpect(jsonPath("$.totalCount").value(1))
                .andExpect(jsonPath("$.items[0].documentId").value(documentId));
    }

    @Test
    @DisplayName("팀장의 유효한 대결자에게도 그 문서가 보이며 원결재자 이름이 함께 오고, 목록에 나온 문서는 대결자가 열 수 있다(200).")
    void proxySeesDocumentWithOriginalApproverAndCanOpenIt() throws Exception {
        LocalDateTime now = LocalDateTime.now(clock);
        organization.proxy(teamHeadId, proxyId, now, now.plusDays(1), null);
        long documentId = submittedDocument("휴가 신청");

        list(proxyAccountId, PENDING)
                .andExpect(jsonPath("$.totalCount").value(1))
                .andExpect(jsonPath("$.items[0].documentId").value(documentId))
                .andExpect(jsonPath("$.items[0].originalApproverName").value("팀장A"));
        view(proxyAccountId, documentId).andExpect(status().isOk());
    }

    @Test
    @DisplayName("아직 시작하지 않았거나 취소된 대결 배정의 대결자, 그리고 자기 문서의 대결자로 지정된 기안자에게는 보이지 않는다.")
    void notStartedOrCanceledProxyAndDrafterProxyDoNotSeeDocument() throws Exception {
        LocalDateTime now = LocalDateTime.now(clock);
        organization.proxy(teamHeadId, proxyId, now.plusDays(1), now.plusDays(2), null);
        organization.proxy(teamHeadId, proxyId, now, now.plusDays(1), now);
        organization.proxy(teamHeadId, drafterId, now, now.plusDays(1), null);
        submittedDocument("휴가 신청");

        list(proxyAccountId, PENDING)
                .andExpect(jsonPath("$.totalCount").value(0));
        list(drafterAccountId, PENDING)
                .andExpect(jsonPath("$.totalCount").value(0));
    }

    @Test
    @DisplayName("기안자가 회수하면 팀장의 결재할 문서에서 빠지고, 내 문서에는 임시저장(DRAFT)으로 남으며 지금 차례가 비어 있다.")
    void withdrawnDocumentLeavesPendingAndStaysInMineAsDraft() throws Exception {
        long documentId = submittedDocument("휴가 신청");

        withdraw(drafterAccountId, documentId).andExpect(status().isOk());

        list(teamHeadAccountId, PENDING)
                .andExpect(jsonPath("$.totalCount").value(0));
        list(drafterAccountId, MINE)
                .andExpect(jsonPath("$.totalCount").value(1))
                .andExpect(jsonPath("$.items[0].documentId").value(documentId))
                .andExpect(jsonPath("$.items[0].documentStatus").value("DRAFT"))
                .andExpect(jsonPath("$.items[0].currentApproverName").value(nullValue()))
                .andExpect(jsonPath("$.items[0].waitingDays").value(nullValue()));
    }

    @Test
    @DisplayName("내 문서에는 내가 기안한 임시저장과 결재 중 문서가 최근에 바뀐 것부터 보이고, 결재 중이면 지금 차례인 사람이 함께 온다. 남의 문서는 보이지 않는다.")
    void mineShowsOnlyMyDocumentsWithCurrentApprover() throws Exception {
        long submittedId = submittedDocument("휴가 신청");
        long draftId = draft("출장 신청");

        list(drafterAccountId, MINE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(2))
                .andExpect(jsonPath("$.items[0].documentId").value(draftId))
                .andExpect(jsonPath("$.items[0].documentStatus").value("DRAFT"))
                .andExpect(jsonPath("$.items[0].submissionRound").value(nullValue()))
                .andExpect(jsonPath("$.items[0].withdrawable").value(false))
                .andExpect(jsonPath("$.items[1].documentId").value(submittedId))
                .andExpect(jsonPath("$.items[1].documentStatus").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.items[1].currentApproverName").value("팀장A"))
                .andExpect(jsonPath("$.items[1].waitingDays").value(0))
                .andExpect(jsonPath("$.items[1].delayed").value(false));
        list(teamHeadAccountId, MINE)
                .andExpect(jsonPath("$.totalCount").value(0));
    }

    @Test
    @DisplayName("내 문서는 아무도 승인하지 않은 동안에만 회수할 수 있다(withdrawable true)고 알려 주고, 그 값은 문서 보기와 같다.")
    void mineTellsWithdrawableUntilFirstApproval() throws Exception {
        long documentId = submittedDocument("휴가 신청");

        list(drafterAccountId, MINE)
                .andExpect(jsonPath("$.items[0].submissionRound").value(1))
                .andExpect(jsonPath("$.items[0].withdrawable").value(true));
        view(drafterAccountId, documentId)
                .andExpect(jsonPath("$.viewer.withdrawable").value(true));

        approve(teamHeadAccountId, documentId).andExpect(status().isOk());

        list(drafterAccountId, MINE)
                .andExpect(jsonPath("$.items[0].withdrawable").value(false));
        view(drafterAccountId, documentId)
                .andExpect(jsonPath("$.viewer.withdrawable").value(false));
    }

    @Test
    @DisplayName("1회차에 승인이 있었어도 반려된 뒤 재상신하면, 2회차에는 승인이 없으므로 내 문서와 문서 보기 모두 회수할 수 있다고 알려 준다.")
    void approvalInEarlierRoundDoesNotBlockWithdrawal() throws Exception {
        long documentId = submittedDocument("휴가 신청");
        approve(teamHeadAccountId, documentId).andExpect(status().isOk());
        reject(officeHeadAccountId, documentId).andExpect(status().isOk());

        list(drafterAccountId, MINE)
                .andExpect(jsonPath("$.items[0].documentStatus").value("REJECTED"))
                .andExpect(jsonPath("$.items[0].withdrawable").value(false));

        resubmit(drafterAccountId, documentId).andExpect(status().isOk());

        list(drafterAccountId, MINE)
                .andExpect(jsonPath("$.items[0].submissionRound").value(2))
                .andExpect(jsonPath("$.items[0].withdrawable").value(true));
        view(drafterAccountId, documentId)
                .andExpect(jsonPath("$.viewer.withdrawable").value(true));
    }

    @Test
    @DisplayName("지금 칸에 도착한 지 3일이 지나면 두 목록 모두 지연(delayed)으로 표시한다.")
    void threeDaysWaitingIsDelayed() throws Exception {
        long documentId = submittedDocument("휴가 신청");
        jdbcTemplate.update("""
                UPDATE approval_line
                SET    arrived_at = ?
                WHERE  document_id = ? AND approval_line_status = 'CURRENT'
                """, LocalDateTime.now(clock).minusDays(3), documentId);

        list(teamHeadAccountId, PENDING)
                .andExpect(jsonPath("$.items[0].waitingDays").value(3))
                .andExpect(jsonPath("$.items[0].delayed").value(true));
        list(drafterAccountId, MINE)
                .andExpect(jsonPath("$.items[0].waitingDays").value(3))
                .andExpect(jsonPath("$.items[0].delayed").value(true));
    }

    @Test
    @DisplayName("결재할 문서는 도착이 오래된 것부터 나오고, page와 size로 나눠 받으며 totalCount는 전체 수다.")
    void pendingIsOrderedByArrivalAndPaged() throws Exception {
        long first = submittedDocument("첫째");
        long second = submittedDocument("둘째");
        long third = submittedDocument("셋째");

        list(teamHeadAccountId, PENDING + "?page=0&size=2")
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalCount").value(3))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].documentId").value(first))
                .andExpect(jsonPath("$.items[1].documentId").value(second));
        list(teamHeadAccountId, PENDING + "?page=1&size=2")
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].documentId").value(third));
    }

    @Test
    @DisplayName("긴급 문서는 나중에 도착해도 일반 문서보다 먼저 나오고, 긴급끼리와 일반끼리는 도착이 오래된 것부터 나온다.")
    void urgentDocumentsComeFirstInPending() throws Exception {
        long first = submittedDocument("첫째");
        long second = submittedDocument("둘째");
        long firstUrgent = submittedUrgentDocument("긴급 첫째");
        long secondUrgent = submittedUrgentDocument("긴급 둘째");

        list(teamHeadAccountId, PENDING + "?page=0&size=2")
                .andExpect(jsonPath("$.totalCount").value(4))
                .andExpect(jsonPath("$.items[0].documentId").value(firstUrgent))
                .andExpect(jsonPath("$.items[0].urgent").value(true))
                .andExpect(jsonPath("$.items[1].documentId").value(secondUrgent));
        list(teamHeadAccountId, PENDING + "?page=1&size=2")
                .andExpect(jsonPath("$.items[0].documentId").value(first))
                .andExpect(jsonPath("$.items[0].urgent").value(false))
                .andExpect(jsonPath("$.items[1].documentId").value(second));
    }

    @Test
    @DisplayName("결재할 문서는 팀장이 열람하기 전까지 미열람(unviewed)이고, 미열람 수는 지금 페이지가 아니라 전체에서 센다. 열람하면 미열람 수에서 빠진다.")
    void viewingDocumentClearsUnviewed() throws Exception {
        long first = submittedDocument("첫째");
        submittedDocument("둘째");

        list(teamHeadAccountId, PENDING + "?page=0&size=1")
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].unviewed").value(true))
                .andExpect(jsonPath("$.unviewedCount").value(2));

        view(teamHeadAccountId, first).andExpect(status().isOk());

        list(teamHeadAccountId, PENDING)
                .andExpect(jsonPath("$.totalCount").value(2))
                .andExpect(jsonPath("$.unviewedCount").value(1))
                .andExpect(jsonPath("$.items[0].unviewed").value(false))
                .andExpect(jsonPath("$.items[1].unviewed").value(true));
    }

    @Test
    @DisplayName("미열람은 사람마다 따로 센다. 팀장이 열람해도 팀장의 대결자에게는 미열람으로 남는다.")
    void unviewedIsCountedPerAccount() throws Exception {
        LocalDateTime now = LocalDateTime.now(clock);
        organization.proxy(teamHeadId, proxyId, now, now.plusDays(1), null);
        long documentId = submittedDocument("휴가 신청");

        view(teamHeadAccountId, documentId).andExpect(status().isOk());

        list(teamHeadAccountId, PENDING)
                .andExpect(jsonPath("$.unviewedCount").value(0));
        list(proxyAccountId, PENDING)
                .andExpect(jsonPath("$.unviewedCount").value(1))
                .andExpect(jsonPath("$.items[0].unviewed").value(true));
    }

    @Test
    @DisplayName("실장이 자기 차례가 오기 전에 열람한 것은 세지 않으므로, 팀장이 승인해 차례가 오면 미열람으로 보인다.")
    void viewBeforeTurnDoesNotCount() throws Exception {
        long documentId = submittedDocument("휴가 신청");
        view(officeHeadAccountId, documentId).andExpect(status().isOk());

        approve(teamHeadAccountId, documentId).andExpect(status().isOk());

        list(officeHeadAccountId, PENDING)
                .andExpect(jsonPath("$.unviewedCount").value(1))
                .andExpect(jsonPath("$.items[0].unviewed").value(true));
    }

    @Test
    @DisplayName("팀장이 열람하고 반려한 문서가 재상신되면, 도착 시각이 새로 찍히므로 팀장에게 다시 미열람으로 보인다.")
    void resubmittedDocumentIsUnviewedAgain() throws Exception {
        long documentId = submittedDocument("휴가 신청");
        view(teamHeadAccountId, documentId).andExpect(status().isOk());
        reject(teamHeadAccountId, documentId).andExpect(status().isOk());

        resubmit(drafterAccountId, documentId).andExpect(status().isOk());

        list(teamHeadAccountId, PENDING)
                .andExpect(jsonPath("$.unviewedCount").value(1))
                .andExpect(jsonPath("$.items[0].unviewed").value(true));
    }

    @Test
    @DisplayName("내 문서 요약은 상태별 건수와 상태마다 최근 문서를 돌려주고, 남의 문서는 세지 않는다.")
    void summaryShowsMyDocumentsByStatus() throws Exception {
        long completedId = submittedDocument("완료할 문서");
        approve(teamHeadAccountId, completedId).andExpect(status().isOk());
        approve(officeHeadAccountId, completedId).andExpect(status().isOk());
        long rejectedId = submittedDocument("반려할 문서");
        reject(teamHeadAccountId, rejectedId).andExpect(status().isOk());
        long inProgressId = submittedDocument("결재 중인 문서");
        long draftId = draft("임시저장한 문서");

        list(drafterAccountId, SUMMARY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.counts.totalCount").value(4))
                .andExpect(jsonPath("$.counts.draftCount").value(1))
                .andExpect(jsonPath("$.counts.inProgressCount").value(1))
                .andExpect(jsonPath("$.counts.completedCount").value(1))
                .andExpect(jsonPath("$.counts.rejectedCount").value(1))
                .andExpect(jsonPath("$.inProgressItems[0].documentId").value(inProgressId))
                .andExpect(jsonPath("$.inProgressItems[0].currentApproverName").value("팀장A"))
                .andExpect(jsonPath("$.completedItems[0].documentId").value(completedId))
                .andExpect(jsonPath("$.completedItems[0].documentNo").isNotEmpty())
                .andExpect(jsonPath("$.rejectedItems[0].documentId").value(rejectedId))
                .andExpect(jsonPath("$.draftItems[0].documentId").value(draftId));
        list(teamHeadAccountId, SUMMARY)
                .andExpect(jsonPath("$.counts.totalCount").value(0))
                .andExpect(jsonPath("$.inProgressItems.length()").value(0));
    }

    @Test
    @DisplayName("내 문서 요약의 문서는 상태마다 최근에 바뀐 세 건까지이고, 건수는 전체 수다.")
    void summaryKeepsThreeRecentDocumentsPerStatus() throws Exception {
        draft("첫째");
        long second = draft("둘째");
        long third = draft("셋째");
        long fourth = draft("넷째");

        list(drafterAccountId, SUMMARY)
                .andExpect(jsonPath("$.counts.draftCount").value(4))
                .andExpect(jsonPath("$.draftItems.length()").value(3))
                .andExpect(jsonPath("$.draftItems[0].documentId").value(fourth))
                .andExpect(jsonPath("$.draftItems[1].documentId").value(third))
                .andExpect(jsonPath("$.draftItems[2].documentId").value(second));
    }

    @Test
    @DisplayName("page가 음수이거나 size가 0·51이거나 숫자가 아니면 400 INVALID_REQUEST다.")
    void invalidPagingIsBadRequest() throws Exception {
        for (String query : List.of("?page=-1", "?size=0", "?size=51", "?page=abc")) {
            list(teamHeadAccountId, PENDING + query)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Test
    @DisplayName("사원이 아닌 계정(비상 계정)은 두 목록 모두 빈 목록(200)을, 요약은 0건(200)을 받는다.")
    void nonEmployeeAccountGetsEmptyLists() throws Exception {
        long emergencyAccountId = findEmergencyAccountId();

        list(emergencyAccountId, PENDING)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(0))
                .andExpect(jsonPath("$.unviewedCount").value(0))
                .andExpect(jsonPath("$.items.length()").value(0));
        list(emergencyAccountId, MINE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(0));
        list(emergencyAccountId, SUMMARY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.counts.totalCount").value(0))
                .andExpect(jsonPath("$.draftItems.length()").value(0));
    }

    private long draft(String title) throws Exception {
        return draft(title, false);
    }

    private long draft(String title, boolean urgent) throws Exception {
        String body = """
                {"formId": %d, "title": "%s", "workingContent": {"body": "본문입니다."}, "urgent": %b}"""
                .formatted(formId, title, urgent);
        MvcResult result = mockMvc.perform(post("/api/documents")
                        .with(csrf())
                        .with(authentication(loggedIn(drafterAccountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.parse(result.getResponse().getContentAsString()).read("$.documentId", Long.class);
    }

    private long submittedDocument(String title) throws Exception {
        return submitted(draft(title));
    }

    private long submittedUrgentDocument(String title) throws Exception {
        return submitted(draft(title, true));
    }

    private long submitted(long documentId) throws Exception {
        mockMvc.perform(post("/api/documents/" + documentId + "/submit")
                        .with(csrf())
                        .with(authentication(loggedIn(drafterAccountId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\": 0}"))
                .andExpect(status().isOk());
        return documentId;
    }

    private ResultActions list(long accountId, String url) throws Exception {
        return mockMvc.perform(get(url).with(authentication(loggedIn(accountId))));
    }

    private ResultActions view(long accountId, long documentId) throws Exception {
        return mockMvc.perform(get("/api/documents/" + documentId).with(authentication(loggedIn(accountId))));
    }

    private ResultActions approve(long accountId, long documentId) throws Exception {
        return mockMvc.perform(post("/api/documents/" + documentId + "/approve")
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
                .content("{\"submissionRound\": 1, \"opinion\": \"날짜를 다시 확인해 주세요.\"}"));
    }

    private ResultActions resubmit(long accountId, long documentId) throws Exception {
        Integer version = jdbcTemplate.queryForObject(
                "SELECT version FROM document WHERE document_id = ?", Integer.class, documentId);
        return mockMvc.perform(post("/api/documents/" + documentId + "/resubmit")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"version\": %d}".formatted(version)));
    }

    private ResultActions withdraw(long accountId, long documentId) throws Exception {
        return mockMvc.perform(post("/api/documents/" + documentId + "/withdraw")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"submissionRound\": 1}"));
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
