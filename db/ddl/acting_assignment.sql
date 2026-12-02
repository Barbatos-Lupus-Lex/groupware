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
