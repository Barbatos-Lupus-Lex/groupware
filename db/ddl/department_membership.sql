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
	-- UNIQUE KEY / INDEX
	UNIQUE KEY ux_department_membership_end_date_null ((CASE WHEN end_date IS NULL THEN employee_id END)),
	KEY ix_department_membership_employee (employee_id, start_date),
	-- CHECK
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

-- [확인용] SHOW TABLES;

-- [확인용] SHOW INDEX FROM department_membership;

-- [확인용] SELECT CONSTRAINT_NAME, COLUMN_NAME, REFERENCED_TABLE_NAME, REFERENCED_COLUMN_NAME
-- [확인용] FROM information_schema.KEY_COLUMN_USAGE
-- [확인용] WHERE TABLE_SCHEMA = 'groupware'
-- [확인용]   AND TABLE_NAME = 'department_membership'
-- [확인용]   AND REFERENCED_TABLE_NAME IS NOT NULL
-- [확인용] ORDER BY CONSTRAINT_NAME;
