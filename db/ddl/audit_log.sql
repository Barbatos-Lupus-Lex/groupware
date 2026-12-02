CREATE TABLE audit_log (
	audit_log_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	audit_action_type VARCHAR(30) NOT NULL,
	target_account_id BIGINT NULL,
	target_employee_id BIGINT NULL,
	target_table_type VARCHAR(30) NULL,
	target_row_id BIGINT NULL,
	detail VARCHAR(1000) NULL,
	reason VARCHAR(1000) NULL,
	self_related CHAR(1) NOT NULL,
	role_activation_id BIGINT NULL,
	session_login_history_id BIGINT NULL,
	ip_address VARCHAR(45) NULL,
	actual_user_employee_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	INDEX ix_audit_log_created_at (created_at),
	INDEX ix_audit_log_created_by (created_by, created_at),
	INDEX ix_audit_log_target_employee (target_employee_id, created_at),
	CONSTRAINT ck_audit_log_action_type CHECK (audit_action_type IN ('ACCOUNT_CREATED', 'ACCOUNT_LOCKED', 'ACCOUNT_UNLOCKED', 'PASSWORD_RESET', 'EMERGENCY_ACCOUNT_REISSUED', 'EMERGENCY_ACCOUNT_INSPECTED', 'ROLE_CREATED', 'ROLE_PERMISSION_ADDED', 'ROLE_PERMISSION_REMOVED', 'ROLE_GRANTED', 'ROLE_REVOKED', 'EMPLOYEE_UPDATED', 'PERSONAL_DATA_VIEWED', 'APPOINTMENT_CREATED', 'APPOINTMENT_CANCELED', 'ACTING_ASSIGNED', 'REORGANIZATION_APPLIED', 'PROXY_ASSIGNED', 'APPROVAL_LINE_ADMIN_CHANGED', 'RECEPTION_ADMIN_RETURNED', 'RECEPTION_ADMIN_ASSIGNED', 'AUDIT_LOG_SEARCHED', 'SELF_APPROVED')),
	CONSTRAINT ck_audit_log_target_table CHECK (target_table_type IN ('ROLE', 'ROLE_GRANT', 'APPOINTMENT', 'ACTING_ASSIGNMENT', 'REORGANIZATION', 'PROXY_ASSIGNMENT', 'DOCUMENT', 'DOCUMENT_RECEPTION')),
	CONSTRAINT ck_audit_log_self_related CHECK (self_related IN ('Y', 'N')),
	CONSTRAINT ck_audit_log_target CHECK ((target_table_type IS NULL) = (target_row_id IS NULL)),
	CONSTRAINT ck_audit_log_target_match CHECK (((target_table_type <=> 'ROLE') = (audit_action_type IN ('ROLE_CREATED', 'ROLE_PERMISSION_ADDED', 'ROLE_PERMISSION_REMOVED'))) AND ((target_table_type <=> 'ROLE_GRANT') = (audit_action_type IN ('ROLE_GRANTED', 'ROLE_REVOKED'))) AND ((target_table_type <=> 'APPOINTMENT') = (audit_action_type IN ('APPOINTMENT_CREATED', 'APPOINTMENT_CANCELED'))) AND ((target_table_type <=> 'ACTING_ASSIGNMENT') = (audit_action_type = 'ACTING_ASSIGNED')) AND ((target_table_type <=> 'REORGANIZATION') = (audit_action_type = 'REORGANIZATION_APPLIED')) AND ((target_table_type <=> 'PROXY_ASSIGNMENT') = (audit_action_type = 'PROXY_ASSIGNED')) AND ((target_table_type <=> 'DOCUMENT') = (audit_action_type IN ('APPROVAL_LINE_ADMIN_CHANGED', 'SELF_APPROVED'))) AND ((target_table_type <=> 'DOCUMENT_RECEPTION') = (audit_action_type IN ('RECEPTION_ADMIN_RETURNED', 'RECEPTION_ADMIN_ASSIGNED')))),
	CONSTRAINT ck_audit_log_target_account CHECK (audit_action_type NOT IN ('ACCOUNT_CREATED', 'ACCOUNT_LOCKED', 'ACCOUNT_UNLOCKED', 'PASSWORD_RESET', 'EMERGENCY_ACCOUNT_REISSUED', 'EMERGENCY_ACCOUNT_INSPECTED', 'ROLE_GRANTED', 'ROLE_REVOKED') OR target_account_id IS NOT NULL),
	CONSTRAINT ck_audit_log_target_employee CHECK (audit_action_type NOT IN ('EMPLOYEE_UPDATED', 'PERSONAL_DATA_VIEWED', 'APPOINTMENT_CREATED', 'APPOINTMENT_CANCELED') OR target_employee_id IS NOT NULL),
	CONSTRAINT ck_audit_log_detail CHECK (audit_action_type NOT IN ('ACCOUNT_UNLOCKED', 'EMERGENCY_ACCOUNT_INSPECTED', 'ROLE_PERMISSION_ADDED', 'ROLE_PERMISSION_REMOVED', 'EMPLOYEE_UPDATED', 'PERSONAL_DATA_VIEWED', 'APPROVAL_LINE_ADMIN_CHANGED', 'AUDIT_LOG_SEARCHED') OR detail IS NOT NULL),
	CONSTRAINT ck_audit_log_reason CHECK (audit_action_type NOT IN ('ACCOUNT_CREATED', 'ACCOUNT_LOCKED', 'ACCOUNT_UNLOCKED', 'PASSWORD_RESET', 'EMERGENCY_ACCOUNT_REISSUED', 'ROLE_PERMISSION_ADDED', 'ROLE_PERMISSION_REMOVED') OR reason IS NOT NULL),
	CONSTRAINT ck_audit_log_session CHECK ((session_login_history_id IS NULL) = (ip_address IS NULL)),
	CONSTRAINT ck_audit_log_activation CHECK ((role_activation_id IS NOT NULL) = (session_login_history_id IS NOT NULL AND actual_user_employee_id IS NULL AND audit_action_type <> 'SELF_APPROVED')),
	CONSTRAINT ck_audit_log_self CHECK ((audit_action_type <> 'SELF_APPROVED' OR self_related = 'Y') AND (target_account_id <> created_by OR self_related = 'Y')),
	CONSTRAINT ck_audit_log_not_empty CHECK ((detail IS NULL OR detail <> '') AND (reason IS NULL OR TRIM(reason) <> '') AND (ip_address IS NULL OR ip_address <> ''))
) ENGINE = InnoDB;

ALTER TABLE audit_log ADD CONSTRAINT fk_audit_log_target_account FOREIGN KEY (target_account_id) REFERENCES account (account_id);

ALTER TABLE audit_log ADD CONSTRAINT fk_audit_log_target_employee FOREIGN KEY (target_employee_id) REFERENCES employee (employee_id);

ALTER TABLE audit_log ADD CONSTRAINT fk_audit_log_role_activation FOREIGN KEY (role_activation_id) REFERENCES role_activation (role_activation_id);

ALTER TABLE audit_log ADD CONSTRAINT fk_audit_log_actual_user FOREIGN KEY (actual_user_employee_id) REFERENCES employee (employee_id);

ALTER TABLE audit_log ADD CONSTRAINT fk_audit_log_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.audit_log TO 'GW_APP'@'%';
