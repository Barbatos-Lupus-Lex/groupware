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
	-- UNIQUE KEY LINE
	UNIQUE KEY ux_department_change_reverted (reverted_department_change_id), -- 유니크 키로 설정한 이유 : 부서 폐지 한건은 한 번만 되돌릴 수 있다.
	-- CONSTRAINT CHECK LINE
	CONSTRAINT ck_department_change_type CHECK (department_change_type IN ('CREATE','CHANGE_PARENT','RENAME','CHANGE_TYPE','ABOLISH','RESTORE','REORDER')),
	CONSTRAINT ck_department_change_department_type CHECK (department_type IN ('COMPANY','DIVISION','OFFICE','TEAM')),
	CONSTRAINT ck_department_change_new_department_type CHECK (new_department_type IN ('COMPANY','DIVISION','OFFICE','TEAM')),
	-- CONSTRAINT CHECK LINE 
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
	-- CONSTRAINT COMMON CHECK LINE
	CONSTRAINT ck_department_change_name CHECK (new_department_name = TRIM(new_department_name)),
	CONSTRAINT ck_department_change_not_empty CHECK (previous_department_name <> '' AND new_department_name <> '' AND memo <> ''),
	-- CONSTRAINT FOREIGN KEY (자기 참조만 CREATE 안, 13-19 ⑫ B)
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

-- [확인용] show tables;
-- [확인용] SHOW INDEX FROM department_change;

-- [확인용] SELECT CONSTRAINT_NAME, COLUMN_NAME, REFERENCED_TABLE_NAME, REFERENCED_COLUMN_NAME
-- [확인용] FROM information_schema.KEY_COLUMN_USAGE
-- [확인용] WHERE TABLE_SCHEMA = 'groupware'
-- [확인용]   AND TABLE_NAME = 'department_change'
-- [확인용]   AND REFERENCED_TABLE_NAME IS NOT NULL
-- [확인용] ORDER BY CONSTRAINT_NAME;