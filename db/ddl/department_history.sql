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
	-- UNIQUE KEY LINE
	UNIQUE KEY ux_department_history_end_date_null ((CASE WHEN end_date IS NULL THEN department_id END)),
	-- CONSTRAINT CHECK LINE
	CONSTRAINT ck_department_history_date_range CHECK (end_date >= start_date),
	CONSTRAINT ck_department_history_type CHECK (department_type IN ('COMPANY','DIVISION','OFFICE','TEAM')),
	CONSTRAINT ck_department_history_root CHECK ((department_type = 'COMPANY' AND parent_department_id IS NULL) OR (department_type <> 'COMPANY' AND parent_department_id IS NOT NULL)),
	CONSTRAINT ck_department_history_parent CHECK (department_id <> parent_department_id),
	CONSTRAINT ck_department_history_reorganization CHECK (reorganization_id IS NOT NULL OR parent_department_id IS NULL),
	-- CONSTRAINT COMMON CHECK LINE
	CONSTRAINT ck_department_history_name CHECK (department_name = TRIM(department_name)),
	CONSTRAINT ck_department_history_not_empty CHECK (department_name <> '')
)ENGINE = InnoDB;

ALTER TABLE department_history
ADD CONSTRAINT fk_department_history_department FOREIGN KEY (department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_department_history_parent_department FOREIGN KEY (parent_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_department_history_reorganization FOREIGN KEY (reorganization_id) REFERENCES reorganization (reorganization_id),
ADD CONSTRAINT fk_department_history_created_by FOREIGN KEY (created_by) REFERENCES account(account_id);

GRANT INSERT, UPDATE (end_date) ON groupware.department_history TO 'GW_APP'@'%';

-- [확인용] SHOW TABLES;
-- [확인용] SHOW INDEX FROM department_history;

-- [확인용] SHOW CREATE TABLE department_history;

-- [확인용] SELECT CONSTRAINT_NAME, COLUMN_NAME, REFERENCED_TABLE_NAME, REFERENCED_COLUMN_NAME
-- [확인용] FROM information_schema.KEY_COLUMN_USAGE
-- [확인용] WHERE TABLE_SCHEMA = 'groupware'
-- [확인용]   AND TABLE_NAME = 'department_history'
-- [확인용]   AND REFERENCED_TABLE_NAME IS NOT NULL
-- [확인용] ORDER BY CONSTRAINT_NAME;