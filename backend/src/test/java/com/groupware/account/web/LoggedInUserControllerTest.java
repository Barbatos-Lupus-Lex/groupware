package com.groupware.account.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.organization.DepartmentType;
import com.groupware.organization.OrganizationFixture;
import com.groupware.organization.OrganizationFixture.FixtureDepartment;
import com.groupware.organization.OrganizationFixture.FixtureGrade;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@AutoConfigureMockMvc
class LoggedInUserControllerTest {

    private static final String TEST_LOGIN_ID = "test_login";
    private static final long UNUSED_LOGIN_HISTORY_ID = 1L;
    private static final String NO_LOGIN_PASSWORD_HASH = "NO-LOGIN-TEST-ACCOUNT";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    @Autowired
    LoggedInUserControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate, Clock clock) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
    }

    @Test
    @DisplayName("로그인한 사람이 호출하면 200과 로그인 아이디를 돌려주고, 계정 ID는 내보내지 않는다.")
    void meReturnLoginId() throws Exception{
        long accountId = findAccountId(TEST_LOGIN_ID);
        mockMvc.perform(get("/api/me").with(authentication(loggedIn(accountId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loginId").value(TEST_LOGIN_ID))
                .andExpect(jsonPath("$.accountId").doesNotExist());
    }

    @Test
    @DisplayName("사원 계정이면 오늘 소속의 이름과 부서 이름을 함께 돌려준다.")
    void meReturnsEmployeeNameAndDepartmentName() throws Exception {
        LocalDate today = LocalDate.now(clock);
        long createdBy = findFirstRegularAccountId();
        OrganizationFixture organization = OrganizationFixture.prepare(jdbcTemplate, createdBy, clock, today, today);
        FixtureGrade grade = organization.grade();
        FixtureDepartment office = organization.department("실", DepartmentType.OFFICE, organization.companyId());
        long employeeId = organization.employee("사원A", office.id(), grade.id());
        long accountId = insertAccount(employeeId, createdBy);

        mockMvc.perform(get("/api/me").with(authentication(loggedIn(accountId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employee.name").value("사원A"))
                .andExpect(jsonPath("$.employee.departmentName").value(office.name()));
    }

    @Test
    @DisplayName("비상 계정처럼 사원이 아닌 계정이면 employee를 null로 돌려준다.")
    void meReturnsNullEmployeeForNonEmployeeAccount() throws Exception {
        long emergencyAccountId = findEmergencyAccountId();

        mockMvc.perform(get("/api/me").with(authentication(loggedIn(emergencyAccountId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loginId").exists())
                .andExpect(jsonPath("$.employee").value(nullValue()));
    }

    @Test
    @DisplayName("오늘 소속이 아직 시작되지 않은 사원이면 employee를 null로 돌려준다.")
    void meReturnsNullEmployeeBeforeAffiliationStarts() throws Exception {
        LocalDate today = LocalDate.now(clock);
        LocalDate tomorrow = today.plusDays(1);
        long createdBy = findFirstRegularAccountId();
        OrganizationFixture organization = OrganizationFixture.prepare(jdbcTemplate, createdBy, clock, tomorrow, today);
        FixtureGrade grade = organization.grade();
        FixtureDepartment office = organization.department("실", DepartmentType.OFFICE, organization.companyId());
        long employeeId = organization.employee("사원B", office.id(), grade.id());
        long accountId = insertAccount(employeeId, createdBy);

        mockMvc.perform(get("/api/me").with(authentication(loggedIn(accountId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employee").value(nullValue()));
    }

    @Test
    @DisplayName("로그인 하지 않으면 401과 UNAUTHORIZED를 돌려준다.")
    void meWithoutLoginReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("세션의 계정이 DB에 없으면 401과  UNAUTHORIZED를 돌려준다.")
    void mWithMissingAccountReturnsUnauthorized() throws Exception {
        long missingAccountId = Long.MAX_VALUE;
        mockMvc.perform(get("/api/me").with(authentication(loggedIn(missingAccountId))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    private Authentication loggedIn(long accountId) {
        AuthenticatedAccount authenticatedAccount = new AuthenticatedAccount(accountId, UNUSED_LOGIN_HISTORY_ID);
        return UsernamePasswordAuthenticationToken.authenticated(authenticatedAccount, null, List.of());
    }

    private long findAccountId(String loginId) {
        return jdbcTemplate.queryForObject(
                "SELECT account_id FROM account WHERE login_id = ?", Long.class, loginId
        );
    }

    private long insertAccount(long employeeId, long createdBy) {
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
            statement.setObject(4, createdBy);
            statement.setObject(5, now);
            statement.setObject(6, createdBy);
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
