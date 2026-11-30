CREATE TABLE grade_name_history (
	grade_name_history_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	grade_id BIGINT NOT NULL,
	grade_name VARCHAR(100) NOT NULL,
	start_date DATE NOT NULL,
	end_date DATE NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	-- UNIQUE KEY LINE
	UNIQUE KEY ux_grade_name_history_end_date_null ((CASE WHEN end_date IS NULL THEN grade_id END)),
	-- CONSTRAINT CHECK LINE
	CONSTRAINT ck_grade_name_history_name CHECK (grade_name = TRIM(grade_name )),
	CONSTRAINT ck_grade_name_history_date_range CHECK (end_date >= start_date),
	-- CONSTRAINT COMMON CHECK LINE
	CONSTRAINT ck_grade_name_history_not_empty CHECK (grade_name <> '')
) ENGINE = InnoDB;

ALTER TABLE grade_name_history
ADD CONSTRAINT fk_grade_name_history_grade FOREIGN KEY (grade_id) REFERENCES grade (grade_id),
ADD CONSTRAINT fk_grade_name_history_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (end_date) ON groupware.grade_name_history TO 'GW_APP'@'%';

-- [확인용] SHOW TABLES;

-- [확인용] SHOW INDEX FROM grade_name_history;