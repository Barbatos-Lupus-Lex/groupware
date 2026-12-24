package com.groupware.document.service;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.persistence.DocumentRepository;
import com.groupware.document.service.approval.ApproveDocumentRequest;
import com.groupware.document.service.approval.DocumentApproveService;
import com.groupware.document.service.draft.DocumentDraftService;
import com.groupware.document.service.draft.DraftCreatedResponse;
import com.groupware.document.service.draft.DraftRequestFixture;
import com.groupware.document.service.draft.DraftUpdatedResponse;
import com.groupware.document.service.submit.DocumentSubmitService;
import com.groupware.document.service.submit.DocumentSubmittedResponse;
import com.groupware.document.service.submit.SubmitDocumentRequest;
import com.groupware.document.service.withdraw.DocumentWithdrawService;
import com.groupware.document.service.withdraw.WithdrawDocumentRequest;
import com.groupware.form.FormFixture;
import com.groupware.form.RuleConditionType;
import com.groupware.organization.DepartmentType;
import com.groupware.organization.DutyType;
import com.groupware.organization.OrganizationFixture;
import com.groupware.organization.OrganizationFixture.FixtureDepartment;
import com.groupware.organization.OrganizationFixture.FixtureGrade;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;

@Slf4j
@SpringBootTest
@ActiveProfiles("test")
class DocumentApproveWithdrawRaceTest {

    private static final int RACE_COUNT = 100;
    private static final long LOGIN_HISTORY_ID = 4321L;
    private static final long BARRIER_WAIT_SECONDS = 5L;
    private static final long RESULT_WAIT_SECONDS = 15L;
    private static final String NO_LOGIN_PASSWORD_HASH = "NO-LOGIN-TEST-ACCOUNT";
    private static final String DRAFT_TITLE = "휴가 신청";
    private static final String DRAFT_BODY = "휴가를 신청합니다.";

    private final DocumentDraftService documentDraftService;
    private final DocumentSubmitService documentSubmitService;
    private final DocumentApproveService documentApproveService;
    private final DocumentWithdrawService documentWithdrawService;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    @MockitoSpyBean
    private DocumentRepository documentRepository;

    private final AtomicReference<CyclicBarrier> raceBarrier = new AtomicReference<>();
    private ExecutorService executor;
    private long firstRegularAccountId;
    private long twoStepFormId;
    private long oneStepFormId;
    private long teamId;
    private long drafterAccountId;
    private long teamHeadAccountId;

    @Autowired
    DocumentApproveWithdrawRaceTest(DocumentDraftService documentDraftService,
                                    DocumentSubmitService documentSubmitService,
                                    DocumentApproveService documentApproveService,
                                    DocumentWithdrawService documentWithdrawService,
                                    JdbcTemplate jdbcTemplate,
                                    Clock clock) {
        this.documentDraftService = documentDraftService;
        this.documentSubmitService = documentSubmitService;
        this.documentApproveService = documentApproveService;
        this.documentWithdrawService = documentWithdrawService;
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
    }

    @BeforeEach
    void setUp() {
        firstRegularAccountId = findFirstRegularAccountId();
        LocalDate today = LocalDate.now(clock);

        FormFixture form = FormFixture.prepare(jdbcTemplate, firstRegularAccountId, clock);
        twoStepFormId = form.activeForm();
        form.formVersion(twoStepFormId, 1);
        form.approvalRule(twoStepFormId, RuleConditionType.NONE, null, null, DepartmentType.OFFICE, today, null);
        oneStepFormId = form.activeForm();
        form.formVersion(oneStepFormId, 1);
        form.approvalRule(oneStepFormId, RuleConditionType.NONE, null, null, DepartmentType.TEAM, today, null);

        OrganizationFixture organization = OrganizationFixture.prepare(jdbcTemplate, firstRegularAccountId, clock,
                today, today);
        FixtureGrade grade = organization.grade();
        FixtureDepartment office = organization.department("실", DepartmentType.OFFICE, organization.companyId());
        FixtureDepartment team = organization.department("팀", DepartmentType.TEAM, office.id());
        teamId = team.id();

        long officeHeadId = organization.employee("실장B", office.id(), grade.id());
        organization.duty(officeHeadId, office.id(), DutyType.HEAD, today, null);
        long teamHeadId = organization.employee("팀장A", team.id(), grade.id());
        organization.duty(teamHeadId, team.id(), DutyType.HEAD, today, null);
        long drafterId = organization.employee("기안자C", team.id(), grade.id());

        drafterAccountId = insertAccount(drafterId);
        teamHeadAccountId = insertAccount(teamHeadId);

        executor = Executors.newFixedThreadPool(2);
        doAnswer(invocation -> {
            waitAtStartLine();
            return invocation.callRealMethod();
        }).when(documentRepository).findWithCurrentRoundForUpdate(anyLong());
    }

    @AfterEach
    void tearDown() {
        raceBarrier.set(null);
        executor.shutdownNow();
        SecurityContextHolder.clearContext();
    }

    @Tag("race")
    @Test
    @DisplayName("[데이터를 커밋해 남김] 첫 결재자의 승인과 기안자의 회수가 문서 잠금을 함께 요청하면, 100번 모두 한쪽만 성공하고 진 쪽은 업무 답(승인은 DOCUMENT_NOT_IN_PROGRESS, 회수는 APPROVAL_ALREADY_STARTED)을 받으며 문서·결재 칸·이력이 이긴 쪽 하나에 맞는다.")
    void firstApprovalAndWithdrawalRace() throws Exception {
        int approvalWins = 0;
        int withdrawalWins = 0;

        for (int round = 1; round <= RACE_COUNT; round++) {
            long documentId = submittedDocument(twoStepFormId);
            int versionBefore = documentVersion(documentId);

            RaceResult result = race(documentId);

            assertThat(result.approval().succeeded() ^ result.withdrawal().succeeded())
                    .as("%d번째: 한쪽만 성공해야 함 %s", round, result)
                    .isTrue();
            if (result.approval().succeeded()) {
                approvalWins++;
                assertThat(result.withdrawal().errorCode())
                        .as("%d번째: 진 회수의 답 %s", round, result)
                        .isEqualTo(ErrorCode.APPROVAL_ALREADY_STARTED);
                assertFirstApprovalWon(round, documentId, versionBefore);
            } else {
                withdrawalWins++;
                assertThat(result.approval().errorCode())
                        .as("%d번째: 진 승인의 답 %s", round, result)
                        .isEqualTo(ErrorCode.DOCUMENT_NOT_IN_PROGRESS);
                assertWithdrawalWon(round, documentId, versionBefore, 2);
            }
        }

        log.info("첫 승인 대 회수 {}회: 승인 {}회, 회수 {}회", RACE_COUNT, approvalWins, withdrawalWins);
        assertThat(approvalWins + withdrawalWins).isEqualTo(RACE_COUNT);
    }

    @Tag("race")
    @Test
    @DisplayName("[데이터를 커밋해 남김] 마지막 결재자의 승인(완료·채번)과 기안자의 회수가 문서 잠금을 함께 요청하면, 100번 모두 한쪽만 성공하고 진 쪽은 DOCUMENT_NOT_IN_PROGRESS를 받으며, 회수가 이긴 번에는 채번의 다음 번호가 늘지 않는다.")
    void finalApprovalAndWithdrawalRace() throws Exception {
        int approvalWins = 0;
        int withdrawalWins = 0;
        int periodYear = LocalDate.now(clock).getYear();

        for (int round = 1; round <= RACE_COUNT; round++) {
            long documentId = submittedDocument(oneStepFormId);
            int versionBefore = documentVersion(documentId);

            RaceResult result = race(documentId);

            assertThat(result.approval().succeeded() ^ result.withdrawal().succeeded())
                    .as("%d번째: 한쪽만 성공해야 함 %s", round, result)
                    .isTrue();
            if (result.approval().succeeded()) {
                approvalWins++;
                assertThat(result.withdrawal().errorCode())
                        .as("%d번째: 진 회수의 답 %s", round, result)
                        .isEqualTo(ErrorCode.DOCUMENT_NOT_IN_PROGRESS);
                assertFinalApprovalWon(round, documentId);
            } else {
                withdrawalWins++;
                assertThat(result.approval().errorCode())
                        .as("%d번째: 진 승인의 답 %s", round, result)
                        .isEqualTo(ErrorCode.DOCUMENT_NOT_IN_PROGRESS);
                assertWithdrawalWon(round, documentId, versionBefore, 1);
                assertThat(documentNo(documentId)).as("%d번째: 문서 번호", round).isNull();
            }
            assertThat(nextNumberOf(teamId, periodYear))
                    .as("%d번째: 채번의 다음 번호(승인이 이긴 수 + 1)", round)
                    .isEqualTo(approvalWins + 1);
        }

        log.info("마지막 승인 대 회수 {}회: 승인 {}회, 회수 {}회", RACE_COUNT, approvalWins, withdrawalWins);
        assertThat(approvalWins + withdrawalWins).isEqualTo(RACE_COUNT);
    }

    @Test
    @DisplayName("[데이터를 커밋해 남김] 회수한 뒤 작업본을 고쳐 다시 상신하면 2회차가 되고, 결재자가 옛 화면의 1회차로 승인하면 409 DOCUMENT_RESUBMITTED, 2회차로 승인하면 성공한다.")
    void approvalOnOldRoundAfterWithdrawalAndResubmission() {
        long documentId = submittedDocument(twoStepFormId);
        asAccount(drafterAccountId, () -> documentWithdrawService.withdraw(
                authenticatedAccount(drafterAccountId), documentId, new WithdrawDocumentRequest(1, null)));

        int workingVersion = documentVersion(documentId);
        DraftUpdatedResponse updated = asAccount(drafterAccountId, () -> documentDraftService.updateDraft(
                drafterAccountId, documentId,
                DraftRequestFixture.updateRequest(DRAFT_TITLE, "고친 본문입니다.", false, workingVersion)));
        DocumentSubmittedResponse resubmitted = asAccount(drafterAccountId, () -> documentSubmitService.submit(
                authenticatedAccount(drafterAccountId), documentId, new SubmitDocumentRequest(updated.version())));
        assertThat(resubmitted.submissionRound()).isEqualTo(2);

        assertThatThrownBy(() -> asAccount(teamHeadAccountId, () -> documentApproveService.approve(
                authenticatedAccount(teamHeadAccountId), documentId, new ApproveDocumentRequest(1, null))))
                .isInstanceOf(BusinessException.class)
                .extracting(exception -> ((BusinessException) exception).getErrorCode())
                .isEqualTo(ErrorCode.DOCUMENT_RESUBMITTED);
        asAccount(teamHeadAccountId, () -> documentApproveService.approve(
                authenticatedAccount(teamHeadAccountId), documentId, new ApproveDocumentRequest(2, null)));

        assertThat(lineStatus(documentId, 1, 1)).isEqualTo("STOPPED");
        assertThat(lineStatus(documentId, 1, 2)).isEqualTo("STOPPED");
        assertThat(lineStatus(documentId, 2, 1)).isEqualTo("APPROVED");
        assertThat(lineStatus(documentId, 2, 2)).isEqualTo("CURRENT");
        assertThat(historyCount(documentId, 2, "SUBMITTED")).isEqualTo(1);
        assertThat(historyCount(documentId, 2, "APPROVED")).isEqualTo(1);
        assertThat(historyCount(documentId, 1, "APPROVED")).isZero();
    }

    private RaceResult race(long documentId) throws Exception {
        raceBarrier.set(new CyclicBarrier(2));
        try {
            CompletableFuture<Outcome> approval = runAsync(teamHeadAccountId, () -> documentApproveService.approve(
                    authenticatedAccount(teamHeadAccountId), documentId, new ApproveDocumentRequest(1, null)));
            CompletableFuture<Outcome> withdrawal = runAsync(drafterAccountId, () -> documentWithdrawService.withdraw(
                    authenticatedAccount(drafterAccountId), documentId, new WithdrawDocumentRequest(1, null)));
            return new RaceResult(approval.get(RESULT_WAIT_SECONDS, TimeUnit.SECONDS),
                    withdrawal.get(RESULT_WAIT_SECONDS, TimeUnit.SECONDS));
        } finally {
            raceBarrier.set(null);
        }
    }

    private CompletableFuture<Outcome> runAsync(long accountId, Supplier<?> action) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                asAccount(accountId, action);
                return Outcome.success();
            } catch (BusinessException exception) {
                return Outcome.failure(exception.getErrorCode());
            } catch (RuntimeException exception) {
                return Outcome.unexpected(exception);
            }
        }, executor);
    }

    private <T> T asAccount(long accountId, Supplier<T> action) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                authenticatedAccount(accountId), null, List.of()));
        SecurityContextHolder.setContext(context);
        try {
            return action.get();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private AuthenticatedAccount authenticatedAccount(long accountId) {
        return new AuthenticatedAccount(accountId, LOGIN_HISTORY_ID);
    }

    private void waitAtStartLine() {
        CyclicBarrier barrier = raceBarrier.get();
        if (barrier == null) {
            return;
        }
        try {
            barrier.await(BARRIER_WAIT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception exception) {
            throw new IllegalStateException("출발선에서 다른 요청을 기다리지 못했습니다.", exception);
        }
    }

    private void assertFirstApprovalWon(int round, long documentId, int versionBefore) {
        Map<String, Object> document = documentRow(documentId);
        assertThat(document.get("document_status")).as("%d번째: 문서 상태", round).isEqualTo("IN_PROGRESS");
        assertThat(document.get("version")).as("%d번째: 문서 version", round).isEqualTo(versionBefore);
        assertThat(lineStatus(documentId, 1, 1)).as("%d번째: 1칸", round).isEqualTo("APPROVED");
        assertThat(lineStatus(documentId, 1, 2)).as("%d번째: 2칸", round).isEqualTo("CURRENT");
        assertThat(historyCount(documentId, 1, "APPROVED")).as("%d번째: 승인 이력", round).isEqualTo(1);
        assertThat(historyCount(documentId, 1, "WITHDRAWN")).as("%d번째: 회수 이력", round).isZero();
    }

    private void assertFinalApprovalWon(int round, long documentId) {
        Map<String, Object> document = documentRow(documentId);
        assertThat(document.get("document_status")).as("%d번째: 문서 상태", round).isEqualTo("COMPLETED");
        assertThat(document.get("document_no")).as("%d번째: 문서 번호", round).isNotNull();
        assertThat(lineStatus(documentId, 1, 1)).as("%d번째: 1칸", round).isEqualTo("APPROVED");
        assertThat(historyCount(documentId, 1, "FINAL_APPROVED")).as("%d번째: 완료 이력", round).isEqualTo(1);
        assertThat(historyCount(documentId, 1, "WITHDRAWN")).as("%d번째: 회수 이력", round).isZero();
    }

    private void assertWithdrawalWon(int round, long documentId, int versionBefore, int stepCount) {
        Map<String, Object> document = documentRow(documentId);
        assertThat(document.get("document_status")).as("%d번째: 문서 상태", round).isEqualTo("DRAFT");
        assertThat(document.get("version")).as("%d번째: 문서 version", round).isEqualTo(versionBefore + 1);
        for (int step = 1; step <= stepCount; step++) {
            assertThat(lineStatus(documentId, 1, step)).as("%d번째: %d칸", round, step).isEqualTo("STOPPED");
        }
        assertThat(historyCount(documentId, 1, "WITHDRAWN")).as("%d번째: 회수 이력", round).isEqualTo(1);
        assertThat(historyCount(documentId, 1, "APPROVED")).as("%d번째: 승인 이력", round).isZero();
        assertThat(historyCount(documentId, 1, "FINAL_APPROVED")).as("%d번째: 완료 이력", round).isZero();
    }

    private long submittedDocument(long formId) {
        DraftCreatedResponse created = asAccount(drafterAccountId, () -> documentDraftService.createDraft(
                drafterAccountId, DraftRequestFixture.createRequest(formId, DRAFT_TITLE, DRAFT_BODY, false)));
        asAccount(drafterAccountId, () -> documentSubmitService.submit(authenticatedAccount(drafterAccountId),
                created.documentId(), new SubmitDocumentRequest(created.version())));
        return created.documentId();
    }

    private Map<String, Object> documentRow(long documentId) {
        return jdbcTemplate.queryForMap("""
                SELECT document_status, version, document_no
                FROM   document
                WHERE  document_id = ?
                """, documentId);
    }

    private int documentVersion(long documentId) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject(
                "SELECT version FROM document WHERE document_id = ?", Integer.class, documentId));
    }

    private String documentNo(long documentId) {
        return jdbcTemplate.queryForObject(
                "SELECT document_no FROM document WHERE document_id = ?", String.class, documentId);
    }

    private String lineStatus(long documentId, int submissionRound, int step) {
        return jdbcTemplate.queryForObject("""
                SELECT approval_line_status
                FROM   approval_line
                WHERE  document_id = ? AND submission_round = ? AND step = ?
                """, String.class, documentId, submissionRound, step);
    }

    private int historyCount(long documentId, int submissionRound, String eventType) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM   document_history
                WHERE  document_id = ? AND submission_round = ? AND document_event_type = ?
                """, Integer.class, documentId, submissionRound, eventType));
    }

    private int nextNumberOf(long scopeId, int periodYear) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject("""
                SELECT next_number FROM numbering
                WHERE  numbering_type = 'DOCUMENT_REGISTRATION' AND scope_id = ? AND period_year = ?
                """, Integer.class, scopeId, periodYear));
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

    private record Outcome(boolean succeeded, ErrorCode errorCode, RuntimeException unexpected) {

        static Outcome success() {
            return new Outcome(true, null, null);
        }

        static Outcome failure(ErrorCode errorCode) {
            return new Outcome(false, errorCode, null);
        }

        static Outcome unexpected(RuntimeException exception) {
            return new Outcome(false, null, exception);
        }
    }

    private record RaceResult(Outcome approval, Outcome withdrawal) {
    }
}
