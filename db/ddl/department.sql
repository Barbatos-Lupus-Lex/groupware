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
	-- UNIQUE KEY LINE
	UNIQUE KEY ux_department_code (department_code),
	UNIQUE KEY ux_department_root ((CASE WHEN parent_department_id IS NULL THEN 1 END)),
	UNIQUE KEY ux_department_name_abolished_date_null ((CASE WHEN abolished_date IS NULL THEN department_name END)),
	-- CONSTRAINT CHECK LINE
	CONSTRAINT ck_department_type CHECK (department_type IN ('COMPANY','DIVISION','OFFICE','TEAM')),
	CONSTRAINT ck_department_root CHECK ((department_type = 'COMPANY' AND parent_department_id IS NULL) OR (department_type <> 'COMPANY' AND parent_department_id IS NOT NULL)),
	CONSTRAINT ck_department_date_range CHECK (abolished_date >= established_date),
	CONSTRAINT ck_department_code_upper CHECK (department_code = UPPER(TRIM(department_code))),
	-- CONSTRAINT COMMON CHECK LINE
	CONSTRAINT ck_department_name CHECK (department_name = TRIM(department_name)),
	CONSTRAINT ck_department_not_empty CHECK (department_code <> '' AND department_name <> ''),
	-- CONSTRAINT FOREIGN KEY
	CONSTRAINT fk_department_parent_department FOREIGN KEY(parent_department_id) REFERENCES department(department_id)
)ENGINE = InnoDB;

ALTER TABLE department 
ADD CONSTRAINT fk_department_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_department_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE ON groupware.department TO 'GW_APP'@'%';

-- [확인용] SHOW TABLES;
-- [확인용] SHOW INDEX FROM department;


