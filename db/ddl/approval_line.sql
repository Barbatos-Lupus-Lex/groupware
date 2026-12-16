CREATE TABLE approval_line (
    document_id BIGINT NOT NULL,
    submission_round INT NOT NULL,
    step INT NOT NULL,
    step_department_name VARCHAR(100) NOT NULL,
    step_department_type VARCHAR(30) NOT NULL,
    step_duty_name VARCHAR(100) NULL,
    approval_line_status VARCHAR(30) NOT NULL,
    original_approver_employee_id BIGINT NOT NULL,
    approver_employee_id BIGINT NOT NULL,
    approver_type VARCHAR(30) NOT NULL,
    actual_approver_employee_id BIGINT NULL,
    approval_process_type VARCHAR(30) NULL,
    arrived_at DATETIME(6) NULL,
    processed_at DATETIME(6) NULL,
    opinion VARCHAR(1000) NULL,
    signer_name VARCHAR(100) NULL,
    signer_department_name VARCHAR(100) NULL,
    signer_grade_name VARCHAR(100) NULL,
    signer_duty_name VARCHAR(100) NULL,
    created_at DATETIME(6) NOT NULL,
    created_by BIGINT NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    updated_by BIGINT NOT NULL,

    PRIMARY KEY (document_id, submission_round, step),

    UNIQUE KEY ux_approval_line_current ((CASE WHEN approval_line_status = 'CURRENT' THEN document_id END)),
    KEY ix_approval_line_approver (approver_employee_id, approval_line_status, arrived_at),

    CONSTRAINT ck_approval_line_step CHECK (step >= 1),
    CONSTRAINT ck_approval_line_step_department_type CHECK (step_department_type IN ('COMPANY','DIVISION','OFFICE','TEAM')),
    CONSTRAINT ck_approval_line_status CHECK (approval_line_status IN ('WAITING','CURRENT','APPROVED','REJECTED','STOPPED')),
    CONSTRAINT ck_approval_line_approver_type CHECK (approver_type IN ('HEAD','ACTING','DEPUTY_HEAD','PARENT_HEAD','DRAFTER','ADMIN_ASSIGNED')),
    CONSTRAINT ck_approval_line_process_type CHECK (approval_process_type IN ('SELF','PROXY')),
    CONSTRAINT ck_approval_line_process_type_actual CHECK ((approval_process_type = 'PROXY') = (actual_approver_employee_id <> approver_employee_id)),
    CONSTRAINT ck_approval_line_processed_status CHECK ((approval_line_status IN ('APPROVED','REJECTED')) = (processed_at IS NOT NULL)),
    CONSTRAINT ck_approval_line_processed_together CHECK ((processed_at IS NULL) = (actual_approver_employee_id IS NULL) AND (processed_at IS NULL) = (approval_process_type IS NULL) AND (processed_at IS NULL) = (signer_name IS NULL) AND (processed_at IS NULL) = (signer_department_name IS NULL) AND (processed_at IS NULL) = (signer_grade_name IS NULL) AND (processed_at IS NOT NULL OR signer_duty_name IS NULL) AND (processed_at IS NOT NULL OR opinion IS NULL)),
    CONSTRAINT ck_approval_line_opinion CHECK (approval_line_status <> 'REJECTED' OR opinion IS NOT NULL),
    CONSTRAINT ck_approval_line_arrived CHECK (approval_line_status = 'STOPPED' OR (approval_line_status = 'WAITING') = (arrived_at IS NULL)),
    CONSTRAINT ck_approval_line_not_empty CHECK (step_department_name <> '' AND step_duty_name <> '' AND opinion <> '' AND signer_name <> '' AND signer_department_name <> '' AND signer_grade_name <> '' AND signer_duty_name <> '')
) ENGINE = InnoDB;

ALTER TABLE approval_line
    ADD CONSTRAINT fk_approval_line_document_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round),
    ADD CONSTRAINT fk_approval_line_original_approver_employee FOREIGN KEY (original_approver_employee_id) REFERENCES employee (employee_id),
    ADD CONSTRAINT fk_approval_line_approver_employee FOREIGN KEY (approver_employee_id) REFERENCES employee (employee_id),
    ADD CONSTRAINT fk_approval_line_actual_approver_employee FOREIGN KEY (actual_approver_employee_id) REFERENCES employee (employee_id),
    ADD CONSTRAINT fk_approval_line_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
    ADD CONSTRAINT fk_approval_line_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (approval_line_status, approver_employee_id, approver_type, actual_approver_employee_id, approval_process_type, arrived_at, processed_at, opinion, signer_name, signer_department_name, signer_grade_name, signer_duty_name, updated_at, updated_by) ON groupware.approval_line TO 'GW_APP'@'%';
