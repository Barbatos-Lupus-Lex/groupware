package com.groupware.document.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.Objects;

record SavedDocumentVersion(
        String content,
        long formVersionId,
        String rendererVersion,
        String contentHash,
        long approvalRuleId,
        String drafterName,
        String drafterDepartmentName,
        String drafterGradeName,
        String drafterDutyName,
        long createdBy
) {
    private static final String SELECT_BY_DOCUMENT_AND_ROUND = """
            SELECT content, form_version_id, renderer_version, content_hash, approval_rule_id,
                   drafter_name, drafter_department_name, drafter_grade_name, drafter_duty_name, created_by
            FROM   document_version
            WHERE  document_id = ?
            AND    submission_round = ?
            """;

    private static final RowMapper<SavedDocumentVersion> ROW_MAPPER = (rs, rowNum) -> new SavedDocumentVersion(
            rs.getString("content"),
            rs.getLong("form_version_id"),
            rs.getString("renderer_version"),
            rs.getString("content_hash"),
            rs.getLong("approval_rule_id"),
            rs.getString("drafter_name"),
            rs.getString("drafter_department_name"),
            rs.getString("drafter_grade_name"),
            rs.getString("drafter_duty_name"),
            rs.getLong("created_by")
    );

    SavedDocumentVersion {
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(rendererVersion, "rendererVersion");
        Objects.requireNonNull(contentHash, "contentHash");
    }

    static SavedDocumentVersion findByDocumentAndRound(JdbcTemplate jdbcTemplate, long documentId, int submissionRound) {
        return jdbcTemplate.queryForObject(SELECT_BY_DOCUMENT_AND_ROUND, ROW_MAPPER, documentId, submissionRound);
    }
}
