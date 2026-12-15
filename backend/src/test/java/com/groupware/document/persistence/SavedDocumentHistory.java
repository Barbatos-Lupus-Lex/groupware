package com.groupware.document.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.Objects;

record SavedDocumentHistory(
        String documentEventType,
        long businessActorEmployeeId,
        long sessionLoginHistoryId,
        String contentHash
) {
    private static final String SELECT_BY_DOCUMENT_AND_ROUND = """
            SELECT document_event_type, business_actor_employee_id, session_login_history_id, content_hash
            FROM   document_history
            WHERE  document_id = ?
            AND    submission_round = ?
            """;

    private static final RowMapper<SavedDocumentHistory> ROW_MAPPER = (rs, rowNum) -> new SavedDocumentHistory(
            rs.getString("document_event_type"),
            rs.getLong("business_actor_employee_id"),
            rs.getLong("session_login_history_id"),
            rs.getString("content_hash")
    );

    SavedDocumentHistory {
        Objects.requireNonNull(documentEventType, "documentEventType");
    }

    static SavedDocumentHistory findByDocumentAndRound(JdbcTemplate jdbcTemplate, long documentId, int submissionRound) {
        return jdbcTemplate.queryForObject(SELECT_BY_DOCUMENT_AND_ROUND, ROW_MAPPER, documentId, submissionRound);
    }
}
