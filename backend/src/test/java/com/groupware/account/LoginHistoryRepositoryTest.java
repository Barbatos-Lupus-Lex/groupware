package com.groupware.account;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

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
        Map<String, Object> saved = findById(id);
        assertThat(saved.get("account_id")).isEqualTo(systemAccountId);
        assertThat(saved.get("login_event_type")).isEqualTo("SUCCESS");
        assertThat(saved.get("login_filure_type")).isNull();
    }

    @Test
    @DisplayName("UNKNOWN_ID를 저장하면 account_id가 NULL로 들어간다.")
    void saveUnknownIdStoresNullAccount() {
        LoginHistory history = LoginHistory.unknownId(TEST_IP, TEST_TIME);
        Long id = loginHistoryRepository.save(history);

        Map<String, Object> saved = findById(id);
        assertThat(saved.get("account_id")).isNull();
        assertThat(saved.get("login_event_type")).isEqualTo("FAILURE");
        assertThat(saved.get("login_failure_type")).isEqualTo("UNKNOWN_ID");

    }

    private Long findSystemAccountId() {
        return jdbcTemplate.queryForObject(
                "SELECT account_id FROM account WHERE account_type = 'SYSTEM'", Long.class
        );
    }

    private Map<String, Object> findById(Long id) {
        return jdbcTemplate.queryForMap(
                "SELECT account_id, login_event_type, login_failure_type FROM login_history WHERE login_history_id = ?", id
        );
    }
}
