package com.groupware.document.web;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

record SavedApprovalLine(
        int step,
        String stepDutyName,
        String approvalLineStatus,
        long approverEmployeeId,
        LocalDateTime arrivedAt
) {
    private static final String SELECT_BY_DOCUMENT_AND_ROUND = """
            SELECT step, step_duty_name, approval_line_status, approver_employee_id, arrived_at
            FROM   approval_line
            WHERE  document_id = ?
            AND    submission_round = ?
            ORDER BY step
            """;

    private static final RowMapper<SavedApprovalLine> ROW_MAPPER = (rs, rowNum) -> new SavedApprovalLine(
            rs.getInt("step"),
            rs.getString("step_duty_name"),
            rs.getString("approval_line_status"),
            rs.getLong("approver_employee_id"),
            rs.getObject("arrived_at", LocalDateTime.class)
    );

    SavedApprovalLine {
        Objects.requireNonNull(approvalLineStatus, "approvalLineStatus");
    }

    static List<SavedApprovalLine> findAllByDocument(JdbcTemplate jdbcTemplate, long documentId, int submissionRound) {
        return jdbcTemplate.query(SELECT_BY_DOCUMENT_AND_ROUND, ROW_MAPPER, documentId, submissionRound);
    }
}
