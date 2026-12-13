package com.groupware.account;


import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 테스트가 login_history에 실제로 저장된 값을 확인할 때 읽는다.
 * 컬럼 이름은 이 파일에만 둔다. 이름이 틀리면 Map처럼 null을 돌려주지 않고 예외로 끝난다.
 *
 * @param accountId        account_id. 없는 아이디로 온 시도면 NULL이다
 * @param loginEventType   login_event_type. NULL이면 만들 수 없다
 * @param loginFailureType login_failure_type. 성공이면 NULL이다
 * @param ipAddress        ip_address
 * @param createdAt        created_at. NULL이면 만들 수 없다
 */
public record SavedLoginHistory(
        Long accountId,
        String loginEventType,
        String loginFailureType,
        String ipAddress,
        LocalDateTime createdAt
) {
    private static final String SELECT_FROM = """
            SELECT account_id, login_event_type, login_failure_type, ip_address, created_at
            FROM login_history
            """;

    private static final String SELECT_BY_ID = SELECT_FROM + """
            WHERE login_history_id = ?
            """;

    private static final String SELECT_LATEST_BY_IP = SELECT_FROM + """
            WHERE ip_address = ?
            ORDER BY login_history_id DESC
            LIMIT 1
            """;

    private static final RowMapper<SavedLoginHistory> ROW_MAPPER = (rs, rowNum) -> new SavedLoginHistory(
            rs.getObject("account_id", Long.class),
            rs.getString("login_event_type"),
            rs.getString("login_failure_type"),
            rs.getString("ip_address"),
            rs.getObject("created_at", LocalDateTime.class)
    );

    public SavedLoginHistory {
        Objects.requireNonNull(loginEventType, "loginEventType");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    public static SavedLoginHistory findById(JdbcTemplate jdbcTemplate, Long loginHistoryId) {
        return jdbcTemplate.queryForObject(SELECT_BY_ID, ROW_MAPPER ,loginHistoryId);
    }

    public static SavedLoginHistory findLatestByIp(JdbcTemplate jdbcTemplate, String ipAddress) {
        return jdbcTemplate.queryForObject(SELECT_LATEST_BY_IP, ROW_MAPPER, ipAddress);
    }
}
