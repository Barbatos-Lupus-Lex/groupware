package com.groupware.document;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public record SavedApprovalLine(
        int step,
        String stepDepartmentName,
        String stepDepartmentType,
        String stepDutyName,
        String approvalLineStatus,
        long originalApproverEmployeeId,
        long approverEmployeeId,
        String approverType,
        LocalDateTime arrivedAt,
        long createdBy,
        long updatedBy
) {
    private static final String SELECT_BY_DOCUMENT_AND_ROUND = """
            SELECT step, step_department_name, step_department_type, step_duty_name, approval_line_status,
                   original_approver_employee_id, approver_employee_id, approver_type, arrived_at, created_by, updated_by
            FROM   approval_line
            WHERE  document_id = ?
            AND    submission_round = ?
            ORDER BY step
            """;

    private static final RowMapper<SavedApprovalLine> ROW_MAPPER = (rs, rowNum) -> new SavedApprovalLine(
            rs.getInt("step"),
            rs.getString("step_department_name"),
            rs.getString("step_department_type"),
            rs.getString("step_duty_name"),
            rs.getString("approval_line_status"),
            rs.getLong("original_approver_employee_id"),
            rs.getLong("approver_employee_id"),
            rs.getString("approver_type"),
            rs.getObject("arrived_at", LocalDateTime.class),
            rs.getLong("created_by"),
            rs.getLong("updated_by")
    );

    public SavedApprovalLine {
        Objects.requireNonNull(stepDepartmentName, "stepDepartmentName");
        Objects.requireNonNull(stepDepartmentType, "stepDepartmentType");
        Objects.requireNonNull(approvalLineStatus, "approvalLineStatus");
        Objects.requireNonNull(approverType, "approverType");
    }

    public static List<SavedApprovalLine> findAllByDocument(JdbcTemplate jdbcTemplate, long documentId, int submissionRound) {
        return jdbcTemplate.query(SELECT_BY_DOCUMENT_AND_ROUND, ROW_MAPPER, documentId, submissionRound);
    }
}
