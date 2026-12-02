CREATE TABLE account(
	account_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	account_type VARCHAR(30) NOT NULL,
	employee_id BIGINT NULL,
	login_id VARCHAR(50) NOT NULL,
	password_hash VARCHAR(255) NULL,
	recovery_code_hash VARCHAR(255) NULL,
	temporary_password_expires_at DATETIME(6) NULL,
	failed_login_count INT NOT NULL,
	unlock_at DATETIME(6) NULL,
	locked_at DATETIME(6) NULL,
	login_eligibility_changed_at DATETIME(6) NULL,
	created_by BIGINT NOT NULL,
	created_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	version INT NOT NULL,
	UNIQUE KEY ux_account_system ((CASE WHEN account_type = 'SYSTEM' THEN 1 END)),
	UNIQUE KEY ux_account_emergency ((CASE WHEN account_type = 'EMERGENCY' THEN 1 END)),
	CONSTRAINT ux_account_login_id UNIQUE (login_id),
	CONSTRAINT ux_account_employee UNIQUE (employee_id),
	CONSTRAINT ck_account_type CHECK (account_type IN ('REGULAR', 'EMERGENCY','SYSTEM')),
	CONSTRAINT ck_account_login_id_lower CHECK (login_id = LOWER(login_id)),
	CONSTRAINT ck_account_employee CHECK ((account_type = 'REGULAR' AND employee_id IS NOT NULL) OR (account_type <> 'REGULAR' AND employee_id IS NULL)),
	CONSTRAINT ck_account_secret CHECK ((account_type = 'REGULAR' AND password_hash  IS NOT NULL AND recovery_code_hash IS NULL)
									OR (account_type = 'EMERGENCY' AND password_hash IS NOT NULL AND recovery_code_hash  IS NOT NULL)
									OR (account_type = 'SYSTEM' AND password_hash IS NULL AND recovery_code_hash IS NULL)),
	CONSTRAINT ck_account_not_empty CHECK (login_id <> '' AND (password_hash <> '') AND (recovery_code_hash <> '')),
	CONSTRAINT fk_account_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
	CONSTRAINT fk_account_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id)
) ENGINE = InnoDB;

GRANT INSERT, UPDATE ON groupware.account TO 'GW_APP'@'%';

CREATE TABLE department (
	department_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	department_code VARCHAR(20) NOT NULL,
	department_name VARCHAR(100) NOT NULL,
	parent_department_id BIGINT NULL,
	department_type VARCHAR(30) NOT NULL,
	display_order INT NOT NULL,
	established_date DATE NOT NULL,
	abolished_date DATE NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,

	UNIQUE KEY ux_department_code (department_code),
	UNIQUE KEY ux_department_root ((CASE WHEN parent_department_id IS NULL THEN 1 END)),
	UNIQUE KEY ux_department_name_abolished_date_null ((CASE WHEN abolished_date IS NULL THEN department_name END)),

	CONSTRAINT ck_department_type CHECK (department_type IN ('COMPANY','DIVISION','OFFICE','TEAM')),
	CONSTRAINT ck_department_root CHECK ((department_type = 'COMPANY' AND parent_department_id IS NULL) OR (department_type <> 'COMPANY' AND parent_department_id IS NOT NULL)),
	CONSTRAINT ck_department_date_range CHECK (abolished_date >= established_date),
	CONSTRAINT ck_department_code_upper CHECK (department_code = UPPER(TRIM(department_code))),

	CONSTRAINT ck_department_name CHECK (department_name = TRIM(department_name)),
	CONSTRAINT ck_department_not_empty CHECK (department_code <> '' AND department_name <> ''),

	CONSTRAINT fk_department_parent_department FOREIGN KEY(parent_department_id) REFERENCES department(department_id)
)ENGINE = InnoDB;

ALTER TABLE department
ADD CONSTRAINT fk_department_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_department_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE ON groupware.department TO 'GW_APP'@'%';

CREATE TABLE employee (
	employee_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	employee_no VARCHAR(30) NOT NULL,
	employee_name VARCHAR(100) NOT NULL,
	hire_date DATE NOT NULL,
	termination_date DATE NULL,
	birth_date DATE NULL,
	birthday_visible CHAR(1) NOT NULL,
	personal_data_archived_at DATETIME(6) NULL,
	previous_employee_id BIGINT NULL,
	created_at  DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,

	CONSTRAINT fk_employee_previous_employee FOREIGN KEY (previous_employee_id) REFERENCES employee (employee_id),

	UNIQUE KEY ux_employee_no (employee_no),
	UNIQUE KEY ux_employee_previous_employee (previous_employee_id),

	CONSTRAINT ck_employee_no_upper CHECK (employee_no = UPPER(TRIM(employee_no))),
	CONSTRAINT ck_employee_name CHECK (employee_name = TRIM(employee_name)),
	CONSTRAINT ck_employee_birthday_visible CHECK (birthday_visible IN ('Y','N')),
	CONSTRAINT ck_employee_birth_date_archived CHECK (
    (birth_date IS NOT NULL AND personal_data_archived_at IS NULL)
    OR (birth_date IS NULL AND personal_data_archived_at IS NOT NULL)),

	CONSTRAINT ck_employee_not_empty CHECK (employee_no <> '' AND employee_name <> ''),
	CONSTRAINT ck_employee_date_range CHECK (termination_date >= hire_date)
) ENGINE = InnoDB;

ALTER TABLE employee
ADD CONSTRAINT fk_employee_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_employee_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

ALTER TABLE account
ADD CONSTRAINT fk_account_employee FOREIGN KEY (employee_id) REFERENCES employee (employee_id);

GRANT INSERT, UPDATE ON groupware.employee TO 'GW_APP'@'%';

CREATE TABLE acting_assignment (
	acting_assignment_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	department_id BIGINT NOT NULL,
	acting_employee_id BIGINT NOT NULL,
	priority INT NOT NULL,
	confirmed_at DATETIME(6) NULL,
	canceled_at DATETIME(6) NULL,
	canceled_by BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
	UNIQUE KEY ux_acting_assignment_priority ((CASE WHEN canceled_at IS NULL THEN department_id END), (CASE WHEN canceled_at IS NULL THEN priority END)),
	UNIQUE KEY ux_acting_assignment_employee ((CASE WHEN canceled_at IS NULL THEN department_id END), (CASE WHEN canceled_at IS NULL THEN acting_employee_id END)),
	CONSTRAINT ck_acting_assignment_priority CHECK (priority >= 1),
	CONSTRAINT ck_acting_assignment_cancel CHECK ((canceled_at IS NULL) = (canceled_by IS NULL)),
	CONSTRAINT ck_acting_assignment_cancel_after CHECK (canceled_at IS NULL OR canceled_at >= created_at),
	CONSTRAINT ck_acting_assignment_confirm_after CHECK (confirmed_at IS NULL OR confirmed_at >= created_at)
) ENGINE = InnoDB;

ALTER TABLE acting_assignment ADD CONSTRAINT fk_acting_assignment_department FOREIGN KEY (department_id) REFERENCES department (department_id);

ALTER TABLE acting_assignment ADD CONSTRAINT fk_acting_assignment_employee FOREIGN KEY (acting_employee_id) REFERENCES employee (employee_id);

ALTER TABLE acting_assignment ADD CONSTRAINT fk_acting_assignment_canceled_by FOREIGN KEY (canceled_by) REFERENCES account (account_id);

ALTER TABLE acting_assignment ADD CONSTRAINT fk_acting_assignment_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

ALTER TABLE acting_assignment ADD CONSTRAINT fk_acting_assignment_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (confirmed_at, canceled_at, canceled_by, updated_at, updated_by, version) ON groupware.acting_assignment TO 'GW_APP'@'%';

CREATE TABLE appointment (
	appointment_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	employee_id BIGINT NOT NULL,
	appointment_type VARCHAR(30) NOT NULL,
	effective_date DATE NOT NULL,
	reason VARCHAR(1000) NOT NULL,
	basis_document_no VARCHAR(120) NULL,
	self_related CHAR(1) NOT NULL,
	canceled_at DATETIME(6) NULL,
	canceled_by BIGINT NULL,
	cancel_reason VARCHAR(1000) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,

	UNIQUE KEY ux_appointment_company_opening ((CASE WHEN appointment_type = 'COMPANY_OPENING' THEN 1 END)),
	KEY ix_appointment_effective_date (effective_date),
	CONSTRAINT ck_appointment_type CHECK (appointment_type IN ('COMPANY_OPENING','HIRE','REASSIGNMENT','ABSENCE','RETURN_FROM_ABSENCE','TERMINATION')),
	CONSTRAINT ck_appointment_self_related CHECK (self_related IN ('Y','N')),
	CONSTRAINT ck_appointment_canceled CHECK ((canceled_at IS NULL) = (canceled_by IS NULL) AND (canceled_by IS NULL) = (cancel_reason IS NULL)),
	CONSTRAINT ck_appointment_canceled_at CHECK (canceled_at >= created_at),
	CONSTRAINT ck_appointment_not_empty CHECK (TRIM(reason) <> '' AND basis_document_no <> '' AND TRIM(cancel_reason) <> '')
)ENGINE = InnoDB;

ALTER TABLE appointment
ADD CONSTRAINT fk_appointment_employee FOREIGN KEY (employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_appointment_canceled_by FOREIGN KEY (canceled_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_appointment_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_appointment_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (canceled_at, canceled_by, cancel_reason, updated_at, updated_by, version) ON groupware.appointment TO 'GW_APP'@'%';

CREATE TABLE absence_period (
	absence_period_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	employee_id BIGINT NOT NULL,
	absence_type VARCHAR(30) NOT NULL,
	start_date DATE NOT NULL,
	end_date DATE NULL,
	appointment_id BIGINT NOT NULL,
	end_appointment_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,

	UNIQUE KEY ux_absence_period_end_date_null ((CASE WHEN end_date IS NULL THEN employee_id END)),

	INDEX ix_absence_period_employee (employee_id, start_date),

	CONSTRAINT ck_absence_period_type CHECK (absence_type IN ('PARENTAL', 'FAMILY_CARE', 'ILLNESS', 'PERSONAL')),
	CONSTRAINT ck_absence_period_date_range CHECK (end_date >= start_date),
	CONSTRAINT ck_absence_period_end_appointment CHECK (end_appointment_id IS NULL OR end_date IS NOT NULL)
) ENGINE = InnoDB;

ALTER TABLE absence_period
ADD CONSTRAINT fk_absence_period_employee FOREIGN KEY (employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_absence_period_appointment FOREIGN KEY (appointment_id) REFERENCES appointment (appointment_id),
ADD CONSTRAINT fk_absence_period_end_appointment FOREIGN KEY (end_appointment_id) REFERENCES appointment (appointment_id),
ADD CONSTRAINT fk_absence_period_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_absence_period_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);
GRANT INSERT, UPDATE (end_date, end_appointment_id, updated_at, updated_by, version) ON groupware.absence_period TO 'GW_APP'@'%';

CREATE TABLE department_membership (
	department_membership_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	employee_id BIGINT NOT NULL,
	department_id BIGINT NOT NULL,
	start_date DATE NOT NULL,
	end_date DATE NULL,
	appointment_id BIGINT NOT NULL,
	end_appointment_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,

	UNIQUE KEY ux_department_membership_end_date_null ((CASE WHEN end_date IS NULL THEN employee_id END)),
	KEY ix_department_membership_employee (employee_id, start_date),

	CONSTRAINT ck_department_membership_date_range CHECK (end_date >= start_date),
	CONSTRAINT ck_department_membership_end_appointment CHECK (end_appointment_id IS NULL OR end_date IS NOT NULL)
) ENGINE = InnoDB;

ALTER TABLE department_membership
ADD CONSTRAINT fk_department_membership_employee FOREIGN KEY (employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_department_membership_department FOREIGN KEY (department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_department_membership_appointment FOREIGN KEY (appointment_id) REFERENCES appointment (appointment_id),
ADD CONSTRAINT fk_department_membership_end_appointment FOREIGN KEY (end_appointment_id) REFERENCES appointment (appointment_id),
ADD CONSTRAINT fk_department_membership_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_department_membership_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (end_date, end_appointment_id, updated_at, updated_by, version) ON groupware.department_membership TO 'GW_APP'@'%';

CREATE TABLE duty_assignment (
	duty_assignment_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	department_id BIGINT NOT NULL,
	employee_id BIGINT NOT NULL,
	duty_type VARCHAR(30) NOT NULL,
	start_date DATE NOT NULL,
	end_date DATE NULL,
	appointment_id BIGINT NOT NULL,
	end_appointment_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,

	UNIQUE KEY ux_duty_assignment_head ((CASE WHEN duty_type = 'HEAD' AND end_date IS NULL THEN department_id END)),
	UNIQUE KEY ux_duty_assignment_deputy ((CASE WHEN duty_type = 'DEPUTY_HEAD' AND end_date IS NULL THEN department_id END)),
	UNIQUE KEY ux_duty_assignment_end_date_null ((CASE WHEN end_date IS NULL THEN employee_id END)),
	KEY ix_duty_assignment_employee (employee_id, start_date),

	CONSTRAINT ck_duty_assignment_type CHECK (duty_type IN ('HEAD','DEPUTY_HEAD','DOCUMENT_HANDLER')),
	CONSTRAINT ck_duty_assignment_date_range CHECK (end_date >= start_date),
	CONSTRAINT ck_duty_assignment_end_appointment CHECK (end_appointment_id IS NULL OR end_date IS NOT NULL)
) ENGINE = InnoDB;

ALTER TABLE duty_assignment
ADD CONSTRAINT fk_duty_assignment_department FOREIGN KEY (department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_duty_assignment_employee FOREIGN KEY (employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_duty_assignment_appointment FOREIGN KEY (appointment_id) REFERENCES appointment (appointment_id),
ADD CONSTRAINT fk_duty_assignment_end_appointment FOREIGN KEY (end_appointment_id) REFERENCES appointment (appointment_id),
ADD CONSTRAINT fk_duty_assignment_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_duty_assignment_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (end_date, end_appointment_id, updated_at, updated_by, version) ON groupware.duty_assignment TO 'GW_APP'@'%';

CREATE TABLE form (
	form_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	form_code VARCHAR(20) NOT NULL,
	active CHAR(1) NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,

	UNIQUE KEY ux_form_code (form_code),

	CONSTRAINT ck_form_code_upper CHECK (form_code = UPPER(TRIM(form_code))),
	CONSTRAINT ck_form_active CHECK (active IN ('Y','N')),
	CONSTRAINT ck_form_not_empty CHECK (form_code <> '')
) ENGINE = InnoDB;

ALTER TABLE form
ADD CONSTRAINT fk_form_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_form_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (active, updated_at, updated_by, version) ON groupware.form TO 'GW_APP'@'%';

CREATE TABLE approval_rule (
	approval_rule_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	form_id BIGINT NOT NULL,
	rule_condition_type VARCHAR(30) NOT NULL,
	condition_min_value DECIMAL(15,2) NULL,
	condition_max_value DECIMAL(15,2) NULL,
	final_approval_department_type VARCHAR(30) NOT NULL,
	start_date DATE NOT NULL,
	end_date DATE NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,

	KEY ix_approval_rule_form (form_id, start_date),

	CONSTRAINT ck_approval_rule_condition_type CHECK (rule_condition_type IN ('NONE','DAYS','AMOUNT')),
	CONSTRAINT ck_approval_rule_condition CHECK ((rule_condition_type = 'NONE') = (condition_min_value IS NULL) AND (rule_condition_type <> 'NONE' OR condition_max_value IS NULL)),
	CONSTRAINT ck_approval_rule_min_value CHECK (condition_min_value >= 0),
	CONSTRAINT ck_approval_rule_range CHECK (condition_max_value > condition_min_value),
	CONSTRAINT ck_approval_rule_final_approval_department_type CHECK (final_approval_department_type IN ('COMPANY','DIVISION','OFFICE','TEAM')),
	CONSTRAINT ck_approval_rule_date_range CHECK (end_date >= start_date)
) ENGINE = InnoDB;

ALTER TABLE approval_rule
ADD CONSTRAINT fk_approval_rule_form FOREIGN KEY (form_id) REFERENCES form (form_id),
ADD CONSTRAINT fk_approval_rule_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_approval_rule_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (end_date, updated_at, updated_by, version) ON groupware.approval_rule TO 'GW_APP'@'%';

CREATE TABLE form_version (
	form_version_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	form_id BIGINT NOT NULL,
	form_version_number INT NOT NULL,
	form_name VARCHAR(100) NOT NULL,
	template MEDIUMTEXT NOT NULL,
	retention_years INT NULL,
	disclosure_scope_type VARCHAR(30) NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,

	UNIQUE KEY ux_form_version_number (form_id, form_version_number),

	CONSTRAINT ck_form_version_name CHECK (form_name = TRIM(form_name)),
	CONSTRAINT ck_form_version_template CHECK (JSON_VALID(template)),
	CONSTRAINT ck_form_version_retention_years CHECK (retention_years >= 1),
	CONSTRAINT ck_form_version_disclosure_scope_type CHECK (disclosure_scope_type IN ('ALL','DEPARTMENT','PRIVATE')),
	CONSTRAINT ck_form_version_not_empty CHECK (form_name <> '')
) ENGINE = InnoDB;

ALTER TABLE form_version
ADD CONSTRAINT fk_form_version_form FOREIGN KEY (form_id) REFERENCES form (form_id),
ADD CONSTRAINT fk_form_version_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.form_version TO 'GW_APP'@'%';

CREATE TABLE document (
	document_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_status VARCHAR(30) NOT NULL,
	form_version_id BIGINT NOT NULL,
	title VARCHAR(200) NOT NULL,
	drafter_employee_id BIGINT NOT NULL,
	draft_department_id BIGINT NULL,
	managing_department_id BIGINT NULL,
	current_handler_employee_id BIGINT NULL,
	disclosure_scope_type VARCHAR(30) NOT NULL,
	urgent CHAR(1) NOT NULL,
	submission_round INT NULL,
	working_content MEDIUMTEXT NULL,
	working_saved_at DATETIME(6) NULL,
	last_submitted_at DATETIME(6) NULL,
	document_no VARCHAR(120) NULL,
	completed_at DATETIME(6) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,

	UNIQUE KEY ux_document_no (document_no),
	KEY ix_document_drafter (drafter_employee_id, last_submitted_at),
	KEY ix_document_managing_department (managing_department_id, completed_at),

	CONSTRAINT ck_document_status CHECK (document_status IN ('DRAFT','IN_PROGRESS','COMPLETED','REJECTED')),
	CONSTRAINT ck_document_title CHECK (title = TRIM(title)),
	CONSTRAINT ck_document_disclosure_scope_type CHECK (disclosure_scope_type IN ('ALL','DEPARTMENT','PRIVATE')),
	CONSTRAINT ck_document_urgent CHECK (urgent IN ('Y','N')),
	CONSTRAINT ck_document_submission_round CHECK (submission_round >= 1),
	CONSTRAINT ck_document_working_content CHECK (JSON_VALID(working_content)),
	CONSTRAINT ck_document_submitted_together CHECK ((draft_department_id IS NULL) = (managing_department_id IS NULL) AND (draft_department_id IS NULL) = (submission_round IS NULL) AND (draft_department_id IS NULL) = (last_submitted_at IS NULL)),
	CONSTRAINT ck_document_submitted_status CHECK (document_status = 'DRAFT' OR submission_round IS NOT NULL),
	CONSTRAINT ck_document_completed CHECK (document_status <> 'COMPLETED' OR (document_no IS NOT NULL AND completed_at IS NOT NULL)),
	CONSTRAINT ck_document_not_empty CHECK (title <> '' AND document_no <> '')
) ENGINE = InnoDB;

ALTER TABLE document
ADD CONSTRAINT fk_document_form_version FOREIGN KEY (form_version_id) REFERENCES form_version (form_version_id),
ADD CONSTRAINT fk_document_drafter_employee FOREIGN KEY (drafter_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_draft_department FOREIGN KEY (draft_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_document_managing_department FOREIGN KEY (managing_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_document_current_handler_employee FOREIGN KEY (current_handler_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_document_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (document_status, form_version_id, title, draft_department_id, managing_department_id, current_handler_employee_id, disclosure_scope_type, urgent, submission_round, working_content, working_saved_at, last_submitted_at, document_no, completed_at, updated_at, updated_by, version) ON groupware.document TO 'GW_APP'@'%';

CREATE TABLE document_reception (
	document_reception_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_id BIGINT NOT NULL,
	recipient_department_id BIGINT NOT NULL,
	recipient_employee_id BIGINT NULL,
	recipient_department_name VARCHAR(100) NOT NULL,
	reception_status VARCHAR(30) NOT NULL,
	handler_employee_id BIGINT NULL,
	acceptance_no VARCHAR(120) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,

	UNIQUE KEY ux_document_reception_target (document_id, recipient_department_id, (COALESCE(recipient_employee_id, 0))),

	UNIQUE KEY ux_document_reception_acceptance_no (acceptance_no),
	CONSTRAINT ck_document_reception_status CHECK (reception_status IN ('PENDING', 'ACCEPTED', 'RETURNED')),
	CONSTRAINT ck_document_reception_accepted CHECK (reception_status <> 'ACCEPTED' OR (handler_employee_id IS NOT NULL AND acceptance_no IS NOT NULL)),
	CONSTRAINT ck_document_reception_not_empty CHECK (recipient_department_name <> '' AND acceptance_no <> '')
) ENGINE = InnoDB;

ALTER TABLE document_reception
ADD CONSTRAINT fk_document_reception_document FOREIGN KEY (document_id) REFERENCES document (document_id),
ADD CONSTRAINT fk_document_reception_recipient_department FOREIGN KEY (recipient_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_document_reception_recipient_employee FOREIGN KEY (recipient_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_handler FOREIGN KEY (handler_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_document_reception_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (reception_status, handler_employee_id, acceptance_no, updated_at, updated_by, version) ON groupware.document_reception TO 'GW_APP'@'%';

CREATE TABLE document_reception_circulation (
	document_reception_circulation_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_reception_id BIGINT NOT NULL,
	target_employee_id BIGINT NOT NULL,
	confirmed_at DATETIME(6) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,

	UNIQUE KEY ux_document_reception_circulation_target (document_reception_id, target_employee_id)
) ENGINE = InnoDB;

ALTER TABLE document_reception_circulation
ADD CONSTRAINT fk_document_reception_circulation_reception FOREIGN KEY (document_reception_id) REFERENCES document_reception (document_reception_id),
ADD CONSTRAINT fk_document_reception_circulation_target FOREIGN KEY (target_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_circulation_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_document_reception_circulation_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (confirmed_at, updated_at, updated_by) ON groupware.document_reception_circulation TO 'GW_APP'@'%';

CREATE TABLE document_reception_history (
	document_reception_history_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_reception_id BIGINT NOT NULL,
	reception_event_type VARCHAR(30) NOT NULL,
	business_actor_employee_id BIGINT NOT NULL,
	handler_employee_id BIGINT NULL,
	reason VARCHAR(1000) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,

	UNIQUE KEY ux_document_reception_history_handed_back ((CASE WHEN reception_event_type = 'HANDED_BACK' THEN document_reception_id END), (CASE WHEN reception_event_type = 'HANDED_BACK' THEN business_actor_employee_id END)),

	CONSTRAINT ck_document_reception_history_event_type CHECK (reception_event_type IN ('ACCEPTED', 'HANDED_BACK', 'ACCEPT_CANCELED', 'RETURNED', 'ADMIN_RETURNED', 'ADMIN_ASSIGNED')),
	CONSTRAINT ck_document_reception_history_handler CHECK ((handler_employee_id IS NOT NULL) = (reception_event_type IN ('ACCEPTED', 'ADMIN_ASSIGNED'))),
	CONSTRAINT ck_document_reception_history_reason CHECK (reception_event_type NOT IN ('RETURNED', 'HANDED_BACK', 'ADMIN_RETURNED') OR reason IS NOT NULL),
	CONSTRAINT ck_document_reception_history_not_empty CHECK (reason <> '')
) ENGINE = InnoDB;

ALTER TABLE document_reception_history
ADD CONSTRAINT fk_document_reception_history_reception FOREIGN KEY (document_reception_id) REFERENCES document_reception (document_reception_id),
ADD CONSTRAINT fk_document_reception_history_business_actor FOREIGN KEY (business_actor_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_history_handler FOREIGN KEY (handler_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_history_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.document_reception_history TO 'GW_APP'@'%';

CREATE TABLE document_reception_resend_request (
	document_reception_resend_request_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	returned_reception_id BIGINT NOT NULL,
	recipient_department_id BIGINT NOT NULL,
	recipient_employee_id BIGINT NULL,
	reason VARCHAR(1000) NULL,
	resend_status VARCHAR(30) NOT NULL,
	approver_employee_id BIGINT NULL,
	processed_at DATETIME(6) NULL,
	new_reception_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,

	UNIQUE KEY ux_document_reception_resend_request_active ((CASE WHEN resend_status IN ('REQUESTED', 'APPROVED') THEN returned_reception_id END)),

	UNIQUE KEY ux_document_reception_resend_request_new_reception (new_reception_id),

	CONSTRAINT ck_document_reception_resend_request_status CHECK (resend_status IN ('REQUESTED', 'APPROVED', 'REJECTED')),
	CONSTRAINT ck_document_reception_resend_request_processed CHECK (((resend_status = 'REQUESTED') = (approver_employee_id IS NULL)) AND ((resend_status = 'REQUESTED') = (processed_at IS NULL))),
	CONSTRAINT ck_document_reception_resend_request_approved CHECK ((resend_status = 'APPROVED') = (new_reception_id IS NOT NULL)),
	CONSTRAINT ck_document_reception_resend_request_not_empty CHECK (reason <> '')
) ENGINE = InnoDB;

ALTER TABLE document_reception_resend_request
ADD CONSTRAINT fk_document_reception_resend_request_returned_reception FOREIGN KEY (returned_reception_id) REFERENCES document_reception (document_reception_id),
ADD CONSTRAINT fk_document_reception_resend_request_new_reception FOREIGN KEY (new_reception_id) REFERENCES document_reception (document_reception_id),
ADD CONSTRAINT fk_document_reception_resend_request_recipient_department FOREIGN KEY (recipient_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_document_reception_resend_request_recipient_employee FOREIGN KEY (recipient_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_resend_request_approver FOREIGN KEY (approver_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_resend_request_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_document_reception_resend_request_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (resend_status, approver_employee_id, processed_at, new_reception_id, updated_at, updated_by) ON groupware.document_reception_resend_request TO 'GW_APP'@'%';

CREATE TABLE document_version (
	document_id BIGINT NOT NULL,
	submission_round INT NOT NULL,
	form_version_id BIGINT NOT NULL,
	content MEDIUMTEXT NOT NULL,
	renderer_version VARCHAR(20) NOT NULL,
	content_hash VARCHAR(64) NOT NULL,
	approval_rule_id BIGINT NOT NULL,
	rule_condition_value DECIMAL(15,2) NULL,
	drafter_name VARCHAR(100) NOT NULL,
	drafter_department_name VARCHAR(100) NOT NULL,
	drafter_grade_name VARCHAR(100) NOT NULL,
	drafter_duty_name VARCHAR(100) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,

	PRIMARY KEY (document_id, submission_round),

	CONSTRAINT ck_document_version_submission_round CHECK (submission_round >= 1),
	CONSTRAINT ck_document_version_content CHECK (JSON_VALID(content)),
	CONSTRAINT ck_document_version_renderer_version CHECK (renderer_version REGEXP '^R[1-9][0-9]*$'),
	CONSTRAINT ck_document_version_content_hash CHECK (content_hash REGEXP '^[0-9a-f]{64}$'),
	CONSTRAINT ck_document_version_rule_condition_value CHECK (rule_condition_value >= 0),
	CONSTRAINT ck_document_version_not_empty CHECK (drafter_name <> '' AND drafter_department_name <> '' AND drafter_grade_name <> '' AND drafter_duty_name <> '')
) ENGINE = InnoDB;

ALTER TABLE document_version
ADD CONSTRAINT fk_document_version_document FOREIGN KEY (document_id) REFERENCES document (document_id),
ADD CONSTRAINT fk_document_version_form_version FOREIGN KEY (form_version_id) REFERENCES form_version (form_version_id),
ADD CONSTRAINT fk_document_version_approval_rule FOREIGN KEY (approval_rule_id) REFERENCES approval_rule (approval_rule_id),
ADD CONSTRAINT fk_document_version_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

ALTER TABLE document
ADD CONSTRAINT fk_document_current_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round);

GRANT INSERT ON groupware.document_version TO 'GW_APP'@'%';

CREATE TABLE approval_line (
	document_id BIGINT NOT NULL,
	submission_round INT NOT NULL,
	step INT NOT NULL,
	approval_line_status VARCHAR(30) NOT NULL,
	original_approver_employee_id BIGINT NOT NULL,
	approver_employee_id BIGINT NOT NULL,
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
	CONSTRAINT ck_approval_line_status CHECK (approval_line_status IN ('WAITING','CURRENT','APPROVED','REJECTED','STOPPED')),
	CONSTRAINT ck_approval_line_process_type CHECK (approval_process_type IN ('SELF','DELEGATED','PROXY','ACTING','VACANCY','ADMIN_CHANGE')),
	CONSTRAINT ck_approval_line_processed_status CHECK ((approval_line_status IN ('APPROVED','REJECTED')) = (processed_at IS NOT NULL)),
	CONSTRAINT ck_approval_line_processed_together CHECK ((processed_at IS NULL) = (actual_approver_employee_id IS NULL) AND (processed_at IS NULL) = (approval_process_type IS NULL) AND (processed_at IS NULL) = (signer_name IS NULL) AND (processed_at IS NULL) = (signer_department_name IS NULL) AND (processed_at IS NULL) = (signer_grade_name IS NULL) AND (processed_at IS NOT NULL OR signer_duty_name IS NULL) AND (processed_at IS NOT NULL OR opinion IS NULL)),
	CONSTRAINT ck_approval_line_opinion CHECK (approval_line_status <> 'REJECTED' OR opinion IS NOT NULL),
	CONSTRAINT ck_approval_line_arrived CHECK (approval_line_status = 'STOPPED' OR (approval_line_status = 'WAITING') = (arrived_at IS NULL)),
	CONSTRAINT ck_approval_line_not_empty CHECK (opinion <> '' AND signer_name <> '' AND signer_department_name <> '' AND signer_grade_name <> '' AND signer_duty_name <> '')
) ENGINE = InnoDB;

ALTER TABLE approval_line
ADD CONSTRAINT fk_approval_line_document_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round),
ADD CONSTRAINT fk_approval_line_original_approver_employee FOREIGN KEY (original_approver_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_approval_line_approver_employee FOREIGN KEY (approver_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_approval_line_actual_approver_employee FOREIGN KEY (actual_approver_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_approval_line_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_approval_line_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (approval_line_status, approver_employee_id, actual_approver_employee_id, approval_process_type, arrived_at, processed_at, opinion, signer_name, signer_department_name, signer_grade_name, signer_duty_name, updated_at, updated_by) ON groupware.approval_line TO 'GW_APP'@'%';

CREATE TABLE document_history (
	document_history_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_id BIGINT NOT NULL,
	submission_round INT NOT NULL,
	step INT NULL,
	document_event_type VARCHAR(30) NOT NULL,
	business_actor_employee_id BIGINT NOT NULL,
	reason VARCHAR(1000) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,

	KEY ix_document_history_document (document_id, created_at),
	KEY ix_document_history_approval_line (document_id, submission_round, step),

	CONSTRAINT ck_document_history_event_type CHECK (document_event_type IN ('SUBMITTED','APPROVED','FINAL_APPROVED','REJECTED','WITHDRAWN','RESUBMITTED')),
	CONSTRAINT ck_document_history_step CHECK ((document_event_type IN ('APPROVED','FINAL_APPROVED','REJECTED')) = (step IS NOT NULL)),
	CONSTRAINT ck_document_history_resubmitted_round CHECK (document_event_type <> 'RESUBMITTED' OR submission_round >= 2),
	CONSTRAINT ck_document_history_not_empty CHECK (reason <> '')
) ENGINE = InnoDB;

ALTER TABLE document_history
ADD CONSTRAINT fk_document_history_document FOREIGN KEY (document_id) REFERENCES document (document_id),
ADD CONSTRAINT fk_document_history_document_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round),
ADD CONSTRAINT fk_document_history_approval_line FOREIGN KEY (document_id, submission_round, step) REFERENCES approval_line (document_id, submission_round, step),
ADD CONSTRAINT fk_document_history_business_actor_employee FOREIGN KEY (business_actor_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_history_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.document_history TO 'GW_APP'@'%';

CREATE TABLE document_reference (
	document_reference_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_id BIGINT NOT NULL,
	submission_round INT NOT NULL,
	reference_employee_id BIGINT NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	UNIQUE KEY ux_document_reference_target (document_id, submission_round, reference_employee_id)
) ENGINE = InnoDB;

ALTER TABLE document_reference ADD CONSTRAINT fk_document_reference_document_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round);

ALTER TABLE document_reference ADD CONSTRAINT fk_document_reference_employee FOREIGN KEY (reference_employee_id) REFERENCES employee (employee_id);

ALTER TABLE document_reference ADD CONSTRAINT fk_document_reference_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.document_reference TO 'GW_APP'@'%';

CREATE TABLE document_view_log (
	document_view_log_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_id BIGINT NOT NULL,
	submission_round INT NOT NULL,
	view_route_type VARCHAR(30) NOT NULL,
	view_action_type VARCHAR(30) NOT NULL,
	access_basis_type VARCHAR(30) NOT NULL,
	role_activation_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	CONSTRAINT ck_document_view_log_route_type CHECK (view_route_type IN ('NORMAL', 'ADMIN', 'TERMINATED_EMPLOYEE_DATA')),
	CONSTRAINT ck_document_view_log_action_type CHECK (view_action_type IN ('VIEW', 'DOWNLOAD')),
	CONSTRAINT ck_document_view_log_basis_type CHECK (access_basis_type IN ('DRAFTER', 'APPROVAL_LINE', 'PROXY', 'REFERENCE', 'RECEPTION', 'CIRCULATION', 'DISCLOSURE_DEPARTMENT', 'DISCLOSURE_ALL', 'ADMIN_JIT', 'COMPANY_HEAD')),
	CONSTRAINT ck_document_view_log_admin CHECK ((role_activation_id IS NOT NULL) = (view_route_type IN ('ADMIN', 'TERMINATED_EMPLOYEE_DATA'))),
	CONSTRAINT ck_document_view_log_admin_basis CHECK ((access_basis_type = 'ADMIN_JIT') = (view_route_type IN ('ADMIN', 'TERMINATED_EMPLOYEE_DATA')))
) ENGINE = InnoDB;

ALTER TABLE document_view_log ADD CONSTRAINT fk_document_view_log_document_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round);

ALTER TABLE document_view_log ADD CONSTRAINT fk_document_view_log_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.document_view_log TO 'GW_APP'@'%';

CREATE TABLE grade (
	grade_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	grade_name VARCHAR(100) NOT NULL,
	display_order INT NOT NULL,
	active CHAR(1) NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,

	UNIQUE KEY ux_grade_name ((CASE WHEN active = 'Y' THEN grade_name END)),

	CONSTRAINT ck_grade_name CHECK (grade_name = TRIM(grade_name)),
	CONSTRAINT ck_grade_active CHECK (active IN ('Y','N')),

	CONSTRAINT ck_grade_not_empty CHECK (grade_name <> '')
) ENGINE = InnoDB;

ALTER TABLE grade
ADD CONSTRAINT fk_grade_created_by FOREIGN KEY (created_by) REFERENCES account(account_id),
ADD CONSTRAINT fk_grade_updated_by FOREIGN KEY (updated_by) REFERENCES account(account_id);

GRANT INSERT, UPDATE ON groupware.grade TO 'GW_APP'@'%';

CREATE TABLE grade_name_history (
	grade_name_history_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	grade_id BIGINT NOT NULL,
	grade_name VARCHAR(100) NOT NULL,
	start_date DATE NOT NULL,
	end_date DATE NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,

	UNIQUE KEY ux_grade_name_history_end_date_null ((CASE WHEN end_date IS NULL THEN grade_id END)),

	CONSTRAINT ck_grade_name_history_name CHECK (grade_name = TRIM(grade_name )),
	CONSTRAINT ck_grade_name_history_date_range CHECK (end_date >= start_date),

	CONSTRAINT ck_grade_name_history_not_empty CHECK (grade_name <> '')
) ENGINE = InnoDB;

ALTER TABLE grade_name_history
ADD CONSTRAINT fk_grade_name_history_grade FOREIGN KEY (grade_id) REFERENCES grade (grade_id),
ADD CONSTRAINT fk_grade_name_history_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (end_date) ON groupware.grade_name_history TO 'GW_APP'@'%';

CREATE TABLE grade_period (
	grade_period_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	employee_id BIGINT NOT NULL,
	grade_id BIGINT NOT NULL,
	start_date DATE NOT NULL,
	end_date DATE NULL,
	appointment_id BIGINT NOT NULL,
	end_appointment_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,

	UNIQUE KEY ux_grade_period_end_date_null ((CASE WHEN end_date IS NULL THEN employee_id END)),
	KEY ix_grade_period_employee (employee_id, start_date),

	CONSTRAINT ck_grade_period_date_range CHECK (end_date >= start_date),
	CONSTRAINT ck_grade_period_end_appointment CHECK (end_appointment_id IS NULL OR end_date IS NOT NULL)
) ENGINE = InnoDB;

ALTER TABLE grade_period
ADD CONSTRAINT fk_grade_period_employee FOREIGN KEY (employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_grade_period_grade FOREIGN KEY (grade_id) REFERENCES grade (grade_id),
ADD CONSTRAINT fk_grade_period_appointment FOREIGN KEY (appointment_id) REFERENCES appointment (appointment_id),
ADD CONSTRAINT fk_grade_period_end_appointment FOREIGN KEY (end_appointment_id) REFERENCES appointment (appointment_id),
ADD CONSTRAINT fk_grade_period_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_grade_period_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (end_date, end_appointment_id, updated_at, updated_by, version) ON groupware.grade_period TO 'GW_APP'@'%';

CREATE TABLE login_history (
	login_history_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	account_id BIGINT NULL,
	login_event_type VARCHAR(30) NOT NULL,
	login_failure_type VARCHAR(30) NULL,
	session_login_history_id BIGINT NULL,
	ip_address VARCHAR(45) NULL,
	actual_user_employee_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	INDEX ix_login_history_created_at (created_at),
	INDEX ix_login_history_account (account_id, created_at),
	CONSTRAINT ck_login_history_event_type CHECK (login_event_type IN ('SUCCESS', 'FAILURE', 'LOGOUT', 'TIMEOUT', 'FORCED_END')),
	CONSTRAINT ck_login_history_failure_type CHECK (login_failure_type IN ('UNKNOWN_ID', 'WRONG_PASSWORD', 'WRONG_RECOVERY_CODE', 'LOCKED', 'TERMINATED', 'NOT_YET_JOINED', 'SYSTEM_ACCOUNT')),
	CONSTRAINT ck_login_history_failure CHECK ((login_failure_type IS NOT NULL) = (login_event_type = 'FAILURE')),
	CONSTRAINT ck_login_history_unknown_id CHECK ((account_id IS NULL) = (login_failure_type <=> 'UNKNOWN_ID')),
	CONSTRAINT ck_login_history_session CHECK ((session_login_history_id IS NOT NULL) = (login_event_type IN ('LOGOUT', 'TIMEOUT', 'FORCED_END'))),
	CONSTRAINT ck_login_history_ip CHECK ((ip_address IS NULL) = (login_event_type = 'TIMEOUT')),
	CONSTRAINT ck_login_history_actual_user CHECK (actual_user_employee_id IS NULL OR login_event_type = 'SUCCESS'),
	CONSTRAINT ck_login_history_not_empty CHECK (ip_address IS NULL OR ip_address <> '')
) ENGINE = InnoDB;
ALTER TABLE login_history ADD CONSTRAINT fk_login_history_account FOREIGN KEY (account_id) REFERENCES account (account_id);
ALTER TABLE login_history ADD CONSTRAINT fk_login_history_actual_user FOREIGN KEY (actual_user_employee_id) REFERENCES employee (employee_id);
GRANT INSERT ON groupware.login_history TO 'GW_APP'@'%';

CREATE TABLE notification (
	notification_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	recipient_account_id BIGINT NOT NULL,
	notification_type VARCHAR(30) NOT NULL,
	target_table_type VARCHAR(30) NULL,
	target_row_id BIGINT NULL,
	visible_at DATETIME(6) NOT NULL,
	read_at DATETIME(6) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	INDEX ix_notification_recipient (recipient_account_id, visible_at),
	CONSTRAINT ck_notification_type CHECK (notification_type IN ('DOCUMENT_COMPLETED', 'REFERENCE_ASSIGNED', 'PROXY_ASSIGNED', 'ACTING_ASSIGNED', 'REORGANIZATION_APPLIED', 'MORNING_SUMMARY', 'ROLE_GRANTED', 'ROLE_REVOKED', 'ROLE_PERMISSION_CHANGED')),
	CONSTRAINT ck_notification_target_table CHECK (target_table_type IN ('DOCUMENT', 'PROXY_ASSIGNMENT', 'ACTING_ASSIGNMENT', 'REORGANIZATION', 'ROLE_GRANT', 'ROLE')),
	CONSTRAINT ck_notification_target CHECK ((target_table_type IS NULL) = (target_row_id IS NULL)),
	CONSTRAINT ck_notification_target_match CHECK (((target_table_type <=> 'DOCUMENT') = (notification_type IN ('DOCUMENT_COMPLETED', 'REFERENCE_ASSIGNED'))) AND ((target_table_type <=> 'PROXY_ASSIGNMENT') = (notification_type = 'PROXY_ASSIGNED')) AND ((target_table_type <=> 'ACTING_ASSIGNMENT') = (notification_type = 'ACTING_ASSIGNED')) AND ((target_table_type <=> 'REORGANIZATION') = (notification_type = 'REORGANIZATION_APPLIED')) AND ((target_table_type <=> 'ROLE_GRANT') = (notification_type IN ('ROLE_GRANTED', 'ROLE_REVOKED'))) AND ((target_table_type <=> 'ROLE') = (notification_type = 'ROLE_PERMISSION_CHANGED'))),
	CONSTRAINT ck_notification_visible CHECK (visible_at >= created_at),
	CONSTRAINT ck_notification_read_after CHECK (read_at IS NULL OR read_at >= visible_at)
) ENGINE = InnoDB;

ALTER TABLE notification ADD CONSTRAINT fk_notification_recipient FOREIGN KEY (recipient_account_id) REFERENCES account (account_id);

ALTER TABLE notification ADD CONSTRAINT fk_notification_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (read_at) ON groupware.notification TO 'GW_APP'@'%';

CREATE TABLE numbering (
	numbering_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	numbering_type VARCHAR(30) NOT NULL,
	scope_id BIGINT NOT NULL,
	period_year INT NOT NULL,
	next_number INT NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,

	UNIQUE KEY ux_numbering_key (numbering_type, scope_id, period_year),

	CONSTRAINT ck_numbering_type CHECK (numbering_type IN ('DOCUMENT_REGISTRATION')),
	CONSTRAINT ck_numbering_scope_id CHECK (scope_id >= 0),
	CONSTRAINT ck_numbering_period_year CHECK (period_year = 0 OR period_year BETWEEN 1000 AND 9999),
	CONSTRAINT ck_numbering_next_number CHECK (next_number >= 1)
) ENGINE = InnoDB;

ALTER TABLE numbering
ADD CONSTRAINT fk_numbering_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_numbering_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (next_number, updated_at, updated_by) ON groupware.numbering TO 'GW_APP'@'%';

CREATE TABLE organization_chart_version (
	organization_chart_version_id BIGINT NOT NULL PRIMARY KEY,
	current_version BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,

	CONSTRAINT ck_organization_chart_version_single CHECK (organization_chart_version_id = 1),
	CONSTRAINT ck_organization_chart_version_current CHECK (current_version >= 0)
) ENGINE = InnoDB;

ALTER TABLE organization_chart_version
ADD CONSTRAINT fk_organization_chart_version_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT UPDATE ON groupware.organization_chart_version TO 'GW_APP'@'%';

CREATE TABLE period_change_history (
	period_change_history_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	department_membership_id BIGINT NULL,
	duty_assignment_id BIGINT NULL,
	absence_period_id BIGINT NULL,
	grade_period_id BIGINT NULL,
	previous_end_date DATE NULL,
	reason VARCHAR(1000) NOT NULL,
	appointment_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	CONSTRAINT ck_period_change_history_target CHECK (((department_membership_id IS NOT NULL) + (duty_assignment_id IS NOT NULL) + (absence_period_id IS NOT NULL) + (grade_period_id IS NOT NULL)) = 1),
	CONSTRAINT ck_period_change_history_not_empty CHECK (TRIM(reason) <> '')
) ENGINE = InnoDB;

ALTER TABLE period_change_history ADD CONSTRAINT fk_period_change_history_department_membership FOREIGN KEY (department_membership_id) REFERENCES department_membership (department_membership_id);

ALTER TABLE period_change_history ADD CONSTRAINT fk_period_change_history_duty_assignment FOREIGN KEY (duty_assignment_id) REFERENCES duty_assignment (duty_assignment_id);

ALTER TABLE period_change_history ADD CONSTRAINT fk_period_change_history_absence_period FOREIGN KEY (absence_period_id) REFERENCES absence_period (absence_period_id);

ALTER TABLE period_change_history ADD CONSTRAINT fk_period_change_history_grade_period FOREIGN KEY (grade_period_id) REFERENCES grade_period (grade_period_id);

ALTER TABLE period_change_history ADD CONSTRAINT fk_period_change_history_appointment FOREIGN KEY (appointment_id) REFERENCES appointment (appointment_id);

ALTER TABLE period_change_history ADD CONSTRAINT fk_period_change_history_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.period_change_history TO 'GW_APP'@'%';

CREATE TABLE proxy_assignment (
	proxy_assignment_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	original_approver_employee_id BIGINT NOT NULL,
	proxy_employee_id BIGINT NOT NULL,
	start_at DATETIME(6) NOT NULL,
	end_at DATETIME(6) NOT NULL,
	canceled_at DATETIME(6) NULL,
	canceled_by BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
	INDEX ix_proxy_assignment_original_approver (original_approver_employee_id, start_at),
	CONSTRAINT ck_proxy_assignment_not_self CHECK (original_approver_employee_id <> proxy_employee_id),
	CONSTRAINT ck_proxy_assignment_period CHECK (end_at > start_at),
	CONSTRAINT ck_proxy_assignment_no_backdate CHECK (start_at >= created_at),
	CONSTRAINT ck_proxy_assignment_cancel CHECK ((canceled_at IS NULL) = (canceled_by IS NULL)),
	CONSTRAINT ck_proxy_assignment_cancel_after CHECK (canceled_at IS NULL OR canceled_at >= created_at)
) ENGINE = InnoDB;

ALTER TABLE proxy_assignment ADD CONSTRAINT fk_proxy_assignment_original_approver FOREIGN KEY (original_approver_employee_id) REFERENCES employee (employee_id);

ALTER TABLE proxy_assignment ADD CONSTRAINT fk_proxy_assignment_proxy_employee FOREIGN KEY (proxy_employee_id) REFERENCES employee (employee_id);

ALTER TABLE proxy_assignment ADD CONSTRAINT fk_proxy_assignment_canceled_by FOREIGN KEY (canceled_by) REFERENCES account (account_id);

ALTER TABLE proxy_assignment ADD CONSTRAINT fk_proxy_assignment_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

ALTER TABLE proxy_assignment ADD CONSTRAINT fk_proxy_assignment_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (canceled_at, canceled_by, updated_at, updated_by, version) ON groupware.proxy_assignment TO 'GW_APP'@'%';

CREATE TABLE reorganization (
	reorganization_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	effective_date DATE NOT NULL,
	applied_at DATETIME(6) NULL,
	reason VARCHAR(1000) NOT NULL,
	basis_document_no VARCHAR(120) NULL,
	applied_organization_chart_version BIGINT NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,

	UNIQUE KEY ux_reorganization_applied_organization_chart_version (applied_organization_chart_version),

	CONSTRAINT ck_reorganization_effective_date CHECK (effective_date >= CAST(created_at AS DATE)),
	CONSTRAINT ck_reorganization_applied_organization_chart_version CHECK (applied_organization_chart_version >= 1),
	CONSTRAINT ck_reorganization_applied_at CHECK (applied_at >= created_at),
	CONSTRAINT ck_reorganization_applied_date CHECK (CAST(applied_at AS DATE) >= effective_date),

	CONSTRAINT ck_reorganization_not_empty CHECK (TRIM(reason) <> '' AND basis_document_no <> '')
)ENGINE = InnoDB;

ALTER TABLE reorganization
ADD CONSTRAINT fk_reorganization_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (applied_at) ON groupware.reorganization TO 'GW_APP'@'%';

CREATE TABLE department_change (
	department_change_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	reorganization_id BIGINT NOT NULL,
	department_change_type VARCHAR(30) NOT NULL,
	target_department_id BIGINT NOT NULL,
	previous_parent_department_id BIGINT NULL,
	new_parent_department_id BIGINT NULL,
	previous_department_name VARCHAR(100) NULL,
	new_department_name VARCHAR(100) NULL,
	department_type VARCHAR(30) NULL,
	new_department_type VARCHAR(30) NULL,
	new_display_order INT NULL,
	successor_department_id BIGINT NULL,
	memo VARCHAR(1000) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	reverted_department_change_id BIGINT NULL,

	UNIQUE KEY ux_department_change_reverted (reverted_department_change_id),

	CONSTRAINT ck_department_change_type CHECK (department_change_type IN ('CREATE','CHANGE_PARENT','RENAME','CHANGE_TYPE','ABOLISH','RESTORE','REORDER')),
	CONSTRAINT ck_department_change_department_type CHECK (department_type IN ('COMPANY','DIVISION','OFFICE','TEAM')),
	CONSTRAINT ck_department_change_new_department_type CHECK (new_department_type IN ('COMPANY','DIVISION','OFFICE','TEAM')),

	CONSTRAINT ck_department_change_previous_parent_by_type CHECK ((previous_parent_department_id IS NOT NULL) = (department_change_type = 'CHANGE_PARENT')),
	CONSTRAINT ck_department_change_new_parent_by_type CHECK ((new_parent_department_id IS NOT NULL) = (department_change_type IN ('CREATE','CHANGE_PARENT'))),
	CONSTRAINT ck_department_change_previous_name_by_type CHECK ((previous_department_name IS NOT NULL) = (department_change_type = 'RENAME')),
	CONSTRAINT ck_department_change_new_name_by_type CHECK ((new_department_name IS NOT NULL) = (department_change_type IN ('CREATE','RENAME'))),
	CONSTRAINT ck_department_change_department_type_by_type CHECK ((department_type IS NOT NULL) = (department_change_type <> 'CREATE')),
	CONSTRAINT ck_department_change_new_department_type_by_type CHECK ((new_department_type IS NOT NULL) = (department_change_type IN ('CREATE','CHANGE_TYPE'))),
	CONSTRAINT ck_department_change_new_display_order_by_type CHECK ((new_display_order IS NOT NULL) = (department_change_type IN ('CREATE','REORDER'))),
	CONSTRAINT ck_department_change_successor_by_type CHECK ((successor_department_id IS NOT NULL) = (department_change_type = 'ABOLISH')),
	CONSTRAINT ck_department_change_reverted_by_type CHECK ((reverted_department_change_id IS NOT NULL) = (department_change_type = 'RESTORE')),
	CONSTRAINT ck_department_change_parent CHECK (new_parent_department_id <> target_department_id),
	CONSTRAINT ck_department_change_successor CHECK (successor_department_id <> target_department_id),

	CONSTRAINT ck_department_change_name CHECK (new_department_name = TRIM(new_department_name)),
	CONSTRAINT ck_department_change_not_empty CHECK (previous_department_name <> '' AND new_department_name <> '' AND memo <> ''),

	CONSTRAINT fk_department_change_reverted_department_change FOREIGN KEY (reverted_department_change_id) REFERENCES department_change (department_change_id)
)ENGINE = InnoDB;

ALTER TABLE department_change
ADD CONSTRAINT fk_department_change_reorganization FOREIGN KEY (reorganization_id) REFERENCES reorganization (reorganization_id),
ADD CONSTRAINT fk_department_change_target_department FOREIGN KEY (target_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_department_change_previous_parent_department FOREIGN KEY (previous_parent_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_department_change_new_parent_department FOREIGN KEY (new_parent_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_department_change_successor_department FOREIGN KEY (successor_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_department_change_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.department_change TO 'GW_APP'@'%';

CREATE TABLE department_history (
	department_history_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	department_id BIGINT NOT NULL,
	start_date DATE NOT NULL,
	end_date DATE NULL,
	department_name VARCHAR(100) NOT NULL,
	parent_department_id BIGINT NULL,
	department_type VARCHAR(30) NOT NULL,
	reorganization_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,

	UNIQUE KEY ux_department_history_end_date_null ((CASE WHEN end_date IS NULL THEN department_id END)),

	CONSTRAINT ck_department_history_date_range CHECK (end_date >= start_date),
	CONSTRAINT ck_department_history_type CHECK (department_type IN ('COMPANY','DIVISION','OFFICE','TEAM')),
	CONSTRAINT ck_department_history_root CHECK ((department_type = 'COMPANY' AND parent_department_id IS NULL) OR (department_type <> 'COMPANY' AND parent_department_id IS NOT NULL)),
	CONSTRAINT ck_department_history_parent CHECK (department_id <> parent_department_id),
	CONSTRAINT ck_department_history_reorganization CHECK (reorganization_id IS NOT NULL OR parent_department_id IS NULL),

	CONSTRAINT ck_department_history_name CHECK (department_name = TRIM(department_name)),
	CONSTRAINT ck_department_history_not_empty CHECK (department_name <> '')
)ENGINE = InnoDB;

ALTER TABLE department_history
ADD CONSTRAINT fk_department_history_department FOREIGN KEY (department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_department_history_parent_department FOREIGN KEY (parent_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_department_history_reorganization FOREIGN KEY (reorganization_id) REFERENCES reorganization (reorganization_id),
ADD CONSTRAINT fk_department_history_created_by FOREIGN KEY (created_by) REFERENCES account(account_id);

GRANT INSERT, UPDATE (end_date) ON groupware.department_history TO 'GW_APP'@'%';

CREATE TABLE role (
	role_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	role_name VARCHAR(100) NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
	UNIQUE KEY ux_role_name (role_name),
	CONSTRAINT ck_role_name_trim CHECK (role_name = TRIM(role_name)),
	CONSTRAINT ck_role_not_empty CHECK (role_name <> '')
) ENGINE = InnoDB;

ALTER TABLE role ADD CONSTRAINT fk_role_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

ALTER TABLE role ADD CONSTRAINT fk_role_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (role_name, updated_at, updated_by, version) ON groupware.role TO 'GW_APP'@'%';

CREATE TABLE role_grant (
	role_grant_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	account_id BIGINT NOT NULL,
	role_id BIGINT NOT NULL,
	grant_type VARCHAR(30) NOT NULL,
	start_at DATETIME(6) NOT NULL,
	reason VARCHAR(1000) NOT NULL,
	revoked_at DATETIME(6) NULL,
	revoked_by BIGINT NULL,
	revoke_reason VARCHAR(1000) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
	UNIQUE KEY ux_role_grant_active ((CASE WHEN revoked_at IS NULL THEN account_id END), (CASE WHEN revoked_at IS NULL THEN role_id END)),
	UNIQUE KEY ux_role_grant_id_account (role_grant_id, account_id),
	CONSTRAINT ck_role_grant_type CHECK (grant_type IN ('NORMAL', 'SOLE_ADMIN_SELF')),
	CONSTRAINT ck_role_grant_reason CHECK (TRIM(reason) <> ''),
	CONSTRAINT ck_role_grant_revoke_reason CHECK (revoke_reason IS NULL OR TRIM(revoke_reason) <> ''),
	CONSTRAINT ck_role_grant_self CHECK ((created_by = account_id) = (grant_type = 'SOLE_ADMIN_SELF')),
	CONSTRAINT ck_role_grant_no_backdate CHECK (start_at >= created_at),
	CONSTRAINT ck_role_grant_revoke CHECK ((revoked_at IS NULL) = (revoked_by IS NULL) AND (revoked_by IS NULL) = (revoke_reason IS NULL)),
	CONSTRAINT ck_role_grant_revoke_after CHECK (revoked_at IS NULL OR revoked_at >= created_at)
) ENGINE = InnoDB;
ALTER TABLE role_grant ADD CONSTRAINT fk_role_grant_account FOREIGN KEY (account_id) REFERENCES account (account_id);
ALTER TABLE role_grant ADD CONSTRAINT fk_role_grant_role FOREIGN KEY (role_id) REFERENCES role (role_id);
ALTER TABLE role_grant ADD CONSTRAINT fk_role_grant_revoked_by FOREIGN KEY (revoked_by) REFERENCES account (account_id);
ALTER TABLE role_grant ADD CONSTRAINT fk_role_grant_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);
ALTER TABLE role_grant ADD CONSTRAINT fk_role_grant_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);
GRANT INSERT, UPDATE (revoked_at, revoked_by, revoke_reason, updated_at, updated_by, version) ON groupware.role_grant TO 'GW_APP'@'%';

CREATE TABLE role_activation (
	role_activation_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	role_grant_id BIGINT NOT NULL,
	role_activation_type VARCHAR(30) NOT NULL,
	expires_at DATETIME(6) NULL,
	reason VARCHAR(1000) NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	CONSTRAINT ck_role_activation_type CHECK (role_activation_type IN ('ON', 'EXTEND', 'OFF')),
	CONSTRAINT ck_role_activation_reason CHECK (TRIM(reason) <> ''),
	CONSTRAINT ck_role_activation_expires CHECK ((expires_at IS NOT NULL) = (role_activation_type IN ('ON', 'EXTEND'))),
	CONSTRAINT ck_role_activation_max_hours CHECK (expires_at IS NULL OR (expires_at > created_at AND expires_at <= created_at + INTERVAL 8 HOUR))
) ENGINE = InnoDB;
ALTER TABLE role_activation ADD CONSTRAINT fk_role_activation_role_grant FOREIGN KEY (role_grant_id, created_by) REFERENCES role_grant (role_grant_id, account_id);
ALTER TABLE document_view_log ADD CONSTRAINT fk_document_view_log_role_activation FOREIGN KEY (role_activation_id) REFERENCES role_activation (role_activation_id);
GRANT INSERT ON groupware.role_activation TO 'GW_APP'@'%';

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

CREATE TABLE role_permission (
	role_id BIGINT NOT NULL,
	permission_type VARCHAR(30) NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	PRIMARY KEY (role_id, permission_type),
	CONSTRAINT ck_role_permission_type CHECK (permission_type IN ('APPOINTMENT_WRITE', 'REORGANIZATION_APPLY', 'EMPLOYEE_MANAGE', 'ACCOUNT_MANAGE', 'ROLE_MANAGE', 'AUDIT_LOG_READ', 'DOCUMENT_ADMIN', 'TERMINATED_DATA_READ'))
) ENGINE = InnoDB;
ALTER TABLE role_permission ADD CONSTRAINT fk_role_permission_role FOREIGN KEY (role_id) REFERENCES role (role_id);
ALTER TABLE role_permission ADD CONSTRAINT fk_role_permission_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);
GRANT INSERT, DELETE ON groupware.role_permission TO 'GW_APP'@'%';

CREATE TABLE submission_recipient (
	submission_recipient_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_id BIGINT NOT NULL,
	submission_round INT NOT NULL,
	recipient_department_id BIGINT NOT NULL,
	recipient_employee_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,

	UNIQUE KEY ux_submission_recipient_target (document_id, submission_round, recipient_department_id, (COALESCE(recipient_employee_id, 0)))
) ENGINE = InnoDB;

ALTER TABLE submission_recipient
ADD CONSTRAINT fk_submission_recipient_document_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round),
ADD CONSTRAINT fk_submission_recipient_department FOREIGN KEY (recipient_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_submission_recipient_employee FOREIGN KEY (recipient_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_submission_recipient_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.submission_recipient TO 'GW_APP'@'%';
