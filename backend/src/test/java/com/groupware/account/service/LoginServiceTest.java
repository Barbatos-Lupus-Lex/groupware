package com.groupware.account.service;

import com.groupware.account.domain.LoginFailureType;
import com.groupware.account.SavedLoginHistory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@MockitoSpyBean(types = PasswordEncoder.class)
class LoginServiceTest {

    private static final String TEST_LOGIN_ID = "test_login";
    private static final String TEST_PASSWORD = "bananabananabanana";
    private static final LocalDateTime FIXED_NOW = LocalDateTime.of(2026, 12, 5, 10, 0, 0);
    private final LoginService loginService;
    private final JdbcTemplate jdbcTemplate;
    @Autowired
    private Clock fixedClock;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    LoginServiceTest(
            LoginService loginService,
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder
    ) {
        this.loginService = loginService;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            ZoneId seoul = ZoneId.of("Asia/Seoul");
            return Clock.fixed(FIXED_NOW.atZone(seoul).toInstant(), seoul);
        }
    }

    @Test
    @DisplayName("아이디와 비밀번호가 맞으면 성공하고, 성공 이력이 남는다.")
    void loginSucceedsWithCorrectPassword() {
        String ip = "192.0.2.1";
        Long expectedAccountId = findAccountId(TEST_LOGIN_ID);

        LoginResult loginResult = loginService.login(TEST_LOGIN_ID, TEST_PASSWORD, ip);

        assertThat(loginResult.isSuccess()).isTrue();
        assertThat(loginResult.accountId()).isEqualTo(expectedAccountId);
        SavedLoginHistory saved = SavedLoginHistory.findById(jdbcTemplate, loginResult.loginHistoryId());
        assertThat(saved.accountId()).isEqualTo(expectedAccountId);
        assertThat(saved.loginEventType()).isEqualTo("SUCCESS");
        assertThat(saved.loginFailureType()).isNull();
        assertThat(saved.ipAddress()).isEqualTo(ip);
        assertThat(saved.createdAt()).isEqualTo(FIXED_NOW);
        assertThat(countPasswordComparisons()).isEqualTo(1L);
    }

    @Test
    @DisplayName("아이디를 대문자로 넣어도 소문자로 바꿔 찾으므로 성공한다.")
    void loginSucceedsWithUpperCaseLoginId() {
        String TEST_IPADDRESS = "192.0.2.2";
        String TEST_UPPERCASE_LOGIN_ID = "TEST_LOGIN";

        LoginResult loginResult = loginService.login(TEST_UPPERCASE_LOGIN_ID,TEST_PASSWORD,TEST_IPADDRESS);
        assertThat(loginResult.isSuccess()).isTrue();
        Long successLoginAccountId = loginResult.accountId();
        assertThat(successLoginAccountId).isEqualTo(findAccountId(TEST_LOGIN_ID));
    }

    @Test
    @DisplayName("비밀번호가 틀리면 WRONG_PASSWORD로 실패하고, 이력에는 그 계정이 남는다.")
    void wrongPasswordFailsAndRecordsAccount() {
        String TEST_IPADDRESS = "192.0.2.3";
        String TEST_WRONG_PASSWORD = "APPPPPPPPPLE";

        LoginResult loginResult = loginService.login(TEST_LOGIN_ID,TEST_WRONG_PASSWORD, TEST_IPADDRESS);

        assertThat(loginResult.isSuccess()).isFalse();
        assertThat(loginResult.failureType()).isEqualTo(LoginFailureType.WRONG_PASSWORD);
        SavedLoginHistory saved = SavedLoginHistory.findLatestByIp(jdbcTemplate, TEST_IPADDRESS);
        assertThat(saved.accountId()).isEqualTo(findAccountId(TEST_LOGIN_ID));
        assertThat(saved.loginEventType()).isEqualTo("FAILURE");
        assertThat(saved.loginFailureType()).isEqualTo("WRONG_PASSWORD");
        assertThat(saved.createdAt()).isEqualTo(FIXED_NOW);
        assertThat(countPasswordComparisons()).isEqualTo(1L);
    }

    @Test
    @DisplayName("없는 아이디면 UNKNOWN_ID로 실패하고, 이력에는 계정 없이 남는다.")
    void unknownIdFailsAndRecordsWithoutAccount() {
        String testIp = "192.0.2.4";
        String testUnknownLoginId = "asldkfj";
        String testPassword = "qowuieyrouiy";
        assertThat(countAccounts(testUnknownLoginId)).as("전제: 이 아이디의 계정이 없어야 함").isZero();
        LoginResult loginResult = loginService.login(testUnknownLoginId, testPassword, testIp);

        assertThat(loginResult.isSuccess()).isFalse();
        assertThat(loginResult.failureType()).isEqualTo(LoginFailureType.UNKNOWN_ID);
        SavedLoginHistory saved = SavedLoginHistory.findLatestByIp(jdbcTemplate, testIp);
        assertThat(saved).isNotNull();
        assertThat(saved.loginEventType()).isEqualTo("FAILURE");
        assertThat(saved.loginFailureType()).isEqualTo("UNKNOWN_ID");
        assertThat(saved.accountId()).isNull();
        assertThat(saved.createdAt()).isEqualTo(FIXED_NOW);
        assertThat(countPasswordComparisons()).isEqualTo(1L);

    }

    @Test
    @DisplayName("SYSTEM 계정이면 SYSTEM_ACCOUNT로 실패하고, 이력에는 SYSTEM 계정이 남는다.")
    void systemAccountFailsAndRecordsSystemAccount() {
        String ip = "192.0.2.5";
        String anyPassword = "AnyPassword1!";
        SystemAccount system = findSystemAccount();

        LoginResult loginResult = loginService.login(system.loginId(), anyPassword, ip);

        assertThat(loginResult.isSuccess()).isFalse();
        assertThat(loginResult.failureType()).isEqualTo(LoginFailureType.SYSTEM_ACCOUNT);
        SavedLoginHistory saved = SavedLoginHistory.findLatestByIp(jdbcTemplate, ip);
        assertThat(saved).isNotNull();
        assertThat(saved.loginEventType()).isEqualTo("FAILURE");
        assertThat(saved.loginFailureType()).isEqualTo("SYSTEM_ACCOUNT");
        assertThat(saved.accountId()).isEqualTo(system.accountId());
        assertThat(saved.createdAt()).isEqualTo(FIXED_NOW);
        assertThat(countPasswordComparisons()).isEqualTo(1L);
    }


    private Long findAccountId(String loginId) {

        return jdbcTemplate.queryForObject(
                "SELECT account_id FROM  account WHERE login_id = ?", Long.class, loginId
        );
    }

    private Integer countAccounts(String loginId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM account WHERE login_id = ?", Integer.class, loginId
        );
    }

    private record SystemAccount(Long accountId, String loginId) {
    }

    private SystemAccount findSystemAccount() {
        return jdbcTemplate.queryForObject(
                "SELECT account_id, login_id FROM account WHERE account_type = 'SYSTEM'",
                (rs, rowNum) -> new SystemAccount(rs.getLong("account_id"), rs.getString("login_id"))
        );
    }

    private long countPasswordComparisons() {
        return Mockito.mockingDetails(passwordEncoder).getInvocations().stream()
                .filter(invocation -> invocation.getMethod().getName().equals("matches"))
                .count();
    }



}
