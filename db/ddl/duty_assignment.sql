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
	-- UNIQUE KEY / INDEX
	UNIQUE KEY ux_duty_assignment_head ((CASE WHEN duty_type = 'HEAD' AND end_date IS NULL THEN department_id END)),
	UNIQUE KEY ux_duty_assignment_deputy ((CASE WHEN duty_type = 'DEPUTY_HEAD' AND end_date IS NULL THEN department_id END)),
	UNIQUE KEY ux_duty_assignment_end_date_null ((CASE WHEN end_date IS NULL THEN employee_id END)),
	KEY ix_duty_assignment_employee (employee_id, start_date),
	-- CHECK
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
