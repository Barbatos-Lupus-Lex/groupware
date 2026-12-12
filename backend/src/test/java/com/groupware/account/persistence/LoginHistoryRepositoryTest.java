package com.groupware.account.persistence;

import com.groupware.account.SavedLoginHistory;
import com.groupware.account.domain.LoginHistory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class LoginHistoryRepositoryTest {

    private static final String TEST_IP = "127.0.0.1";
    private static final LocalDateTime TEST_TIME = LocalDateTime.of(2026, 12, 4, 10, 0);

    private final LoginHistoryRepository loginHistoryRepository;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    LoginHistoryRepositoryTest(LoginHistoryRepository loginHistoryRepository, JdbcTemplate jdbcTemplate) {
        this.loginHistoryRepository = loginHistoryRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    @DisplayName("SUCCESS를 저장하면 DB가 생성한 primarykey를 반환 받는다.")
    void saveSuccessReturnsGeneratedId() {
        Long systemAccountId = findSystemAccountId();
        LoginHistory history = LoginHistory.success(systemAccountId, TEST_IP, TEST_TIME);

        Long id = loginHistoryRepository.save(history);

        assertThat(id).isNotNull().isPositive();
        SavedLoginHistory saved = SavedLoginHistory.findById(jdbcTemplate, id);
        assertThat(saved.accountId()).isEqualTo(systemAccountId);
        assertThat(saved.loginEventType()).isEqualTo("SUCCESS");
        assertThat(saved.loginFailureType()).isNull();
        assertThat(saved.ipAddress()).isEqualTo(TEST_IP);
        assertThat(saved.createdAt()).isEqualTo(TEST_TIME);
    }

    @Test
    @DisplayName("UNKNOWN_ID를 저장하면 account_id가 NULL로 들어간다.")
    void saveUnknownIdStoresNullAccount() {
        LoginHistory history = LoginHistory.unknownId(TEST_IP, TEST_TIME);

        Long id = loginHistoryRepository.save(history);

        SavedLoginHistory saved = SavedLoginHistory.findById(jdbcTemplate, id);
        assertThat(saved.accountId()).isNull();
        assertThat(saved.loginEventType()).isEqualTo("FAILURE");
        assertThat(saved.loginFailureType()).isEqualTo("UNKNOWN_ID");
        assertThat(saved.ipAddress()).isEqualTo(TEST_IP);
        assertThat(saved.createdAt()).isEqualTo(TEST_TIME);
    }

    private Long findSystemAccountId() {
        return jdbcTemplate.queryForObject(
                "SELECT account_id FROM account WHERE account_type = 'SYSTEM'", Long.class
        );
    }
}
