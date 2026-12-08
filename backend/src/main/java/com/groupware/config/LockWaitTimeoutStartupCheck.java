package com.groupware.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class LockWaitTimeoutStartupCheck implements ApplicationRunner {

    static final int EXPECTED_SECONDS = 3;
    private static final String LOCK_WAIT_TIMEOUT_SQL = "SELECT @@SESSION.innodb_lock_wait_timeout";

    private final JdbcTemplate jdbcTemplate;

    public LockWaitTimeoutStartupCheck(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Integer actual = jdbcTemplate.queryForObject(LOCK_WAIT_TIMEOUT_SQL, Integer.class);
        verify(actual);
        log.info("커넥션 풀 락 대기 {}초 확인", actual);

    }

    static void verify(Integer actual) {
        if (!Integer.valueOf(EXPECTED_SECONDS).equals(actual)) {
            throw new IllegalStateException(
                    "커넥션 풀의 락 대기가 " + EXPECTED_SECONDS + "초가 아닙니다.(실제 " + actual + "). "
                            + "Tomcat Resource의 connectionInitSqls에 "
                            + "SET SESSION innodb_lock_wait_timeout = " + EXPECTED_SECONDS + " 이 있는지 확인하세요.");
        }
    }
}
