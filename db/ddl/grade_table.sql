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
	-- UNIQUE KEY LINE
	UNIQUE KEY ux_grade_name ((CASE WHEN active = 'Y' THEN grade_name END)),
	-- CONSTRAINT CHECK LINE
	CONSTRAINT ck_grade_name CHECK (grade_name = TRIM(grade_name)),
	CONSTRAINT ck_grade_active CHECK (active IN ('Y','N')),
	-- CONSTRAINT COMMON CHECK LINE
	CONSTRAINT ck_grade_not_empty CHECK (grade_name <> '')
) ENGINE = InnoDB;

ALTER TABLE grade
ADD CONSTRAINT fk_grade_created_by FOREIGN KEY (created_by) REFERENCES account(account_id),
ADD CONSTRAINT fk_grade_updated_by FOREIGN KEY (updated_by) REFERENCES account(account_id);

GRANT INSERT, UPDATE ON groupware.grade TO 'GW_APP'@'%';

-- [확인용] show tables;
-- [확인용] SHOW INDEX FROM grade;