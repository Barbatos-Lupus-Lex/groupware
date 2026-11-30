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
	-- FK LINE
	CONSTRAINT fk_employee_previous_employee FOREIGN KEY (previous_employee_id) REFERENCES employee (employee_id),
	-- UNIQUE KEY LINE
	UNIQUE KEY ux_employee_no (employee_no),
	UNIQUE KEY ux_employee_previous_employee (previous_employee_id),
	-- CONSTRAINT CHECK LINE
	CONSTRAINT ck_employee_no_upper CHECK (employee_no = UPPER(TRIM(employee_no))),
	CONSTRAINT ck_employee_name CHECK (employee_name = TRIM(employee_name)),
	CONSTRAINT ck_employee_birthday_visible CHECK (birthday_visible IN ('Y','N')),
	CONSTRAINT ck_employee_birth_date_archived CHECK (
    (birth_date IS NOT NULL AND personal_data_archived_at IS NULL)
    OR (birth_date IS NULL AND personal_data_archived_at IS NOT NULL)),
	-- CONSTRAINT COMMON CHECK LINE
	CONSTRAINT ck_employee_not_empty CHECK (employee_no <> '' AND employee_name <> ''),
	CONSTRAINT ck_employee_date_range CHECK (termination_date >= hire_date)
) ENGINE = InnoDB;

ALTER TABLE employee 
ADD CONSTRAINT fk_employee_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_employee_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

ALTER TABLE account
ADD CONSTRAINT fk_account_employee FOREIGN KEY (employee_id) REFERENCES employee (employee_id);

GRANT INSERT, UPDATE ON groupware.employee TO 'GW_APP'@'%';

-- [확인용] SHOW CREATE TABLE employee;

-- [확인용] SHOW INDEX FROM employee;

-- [확인용] SHOW CREATE TABLE account;

