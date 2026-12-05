package com.groupware;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
public class DatabaseConnectionTest {

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    DatabaseConnectionTest(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    @DisplayName("테스트는 GW_APP 계정으로 개발 DB에 연결된다.")
    void connectsAsAppAccount() {
        String currentUser = jdbcTemplate.queryForObject("SELECT CURRENT_USER()", String.class);
        assertThat(currentUser).startsWith("GW_APP@");
    }

    @Test
    @DisplayName("테스트 연결의 락 대기는 3초")
    void lockWaitTimeoutIsThreeSeconds() {
        Integer timeout = jdbcTemplate.queryForObject("SELECT @@SESSION.innodb_lock_wait_timeout", Integer.class);
        assertThat(timeout).isEqualTo(3);
    }
}
