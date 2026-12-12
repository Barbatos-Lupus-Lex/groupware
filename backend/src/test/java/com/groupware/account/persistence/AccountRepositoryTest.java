package com.groupware.account.persistence;

import com.groupware.account.domain.Account;
import com.groupware.account.domain.LoginFailureType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class AccountRepositoryTest {

    private static final String TEST_LOGIN_ID = "test_login";

    private final AccountRepository accountRepository;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    AccountRepositoryTest(AccountRepository accountRepository, JdbcTemplate jdbcTemplate) {
        this.accountRepository = accountRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    @DisplayName("일반 계정을 아이디로 찾으면 account id, account type, password hash가 db값과 같다.")
    void findRegularAccountByLoginId() {
        Long expectedId = jdbcTemplate.queryForObject(
                "SELECT account_id FROM account WHERE login_id = ?", Long.class, TEST_LOGIN_ID
        );
        String expectedHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM account WHERE login_id = ?", String.class, TEST_LOGIN_ID
        );

        Optional<Account> found = accountRepository.findByLoginId(TEST_LOGIN_ID);

        assertThat(found).isPresent();
        Account account = found.orElseThrow();
        assertThat(account.getAccountId()).isEqualTo(expectedId);
        assertThat(account.findLoginBlockReason()).isEmpty();
        assertThat(expectedHash.equals(account.getPasswordHash())).isTrue();
    }

    @Test
    @DisplayName("시스템 계정을 찾으면 해시는 NULL이고, 로그인을 막는 이유는 SYSTEM_ACCOUNT이다.")
    void findSystemAccountWithNullHash() {
        String systemLoginId = jdbcTemplate.queryForObject(
                "SELECT login_id FROM account WHERE account_type = 'SYSTEM'", String.class
        );
        Optional<Account> found = accountRepository.findByLoginId(systemLoginId);
        assertThat(found).isPresent();
        Account account = found.orElseThrow();
        assertThat(account.findLoginBlockReason()).contains(LoginFailureType.SYSTEM_ACCOUNT);
        assertThat(account.getPasswordHash()).isNull();
    }

    @Test
    @DisplayName("없는 아이디로 찾으면 빈 Optional을 돌려준다.")
    void findUnknownLoginIdReturnsEmpty() {
        Optional<Account> account = accountRepository.findByLoginId("no_such_login_id");
        assertThat(account).isEmpty();
    }

}
