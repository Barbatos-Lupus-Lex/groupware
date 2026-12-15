package com.groupware.document.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.LocalDateTime;
import java.util.Objects;

record SavedDocument(
        String documentStatus,
        Integer submissionRound,
        Long draftDepartmentId,
        Long managingDepartmentId,
        LocalDateTime lastSubmittedAt,
        String workingContent,
        LocalDateTime workingSavedAt,
        int version
) {
    private static final String SELECT_BY_ID = """
            SELECT document_status, submission_round, draft_department_id, managing_department_id,
                   last_submitted_at, working_content, working_saved_at, version
            FROM   document
            WHERE  document_id = ?
            """;

    private static final RowMapper<SavedDocument> ROW_MAPPER = (rs, rowNum) -> new SavedDocument(
            rs.getString("document_status"),
            rs.getObject("submission_round", Integer.class),
            rs.getObject("draft_department_id", Long.class),
            rs.getObject("managing_department_id", Long.class),
            rs.getObject("last_submitted_at", LocalDateTime.class),
            rs.getString("working_content"),
            rs.getObject("working_saved_at", LocalDateTime.class),
            rs.getInt("version")
    );

    SavedDocument {
        Objects.requireNonNull(documentStatus, "documentStatus");
    }

    static SavedDocument findById(JdbcTemplate jdbcTemplate, long documentId) {
        return jdbcTemplate.queryForObject(SELECT_BY_ID, ROW_MAPPER, documentId);
    }
}
