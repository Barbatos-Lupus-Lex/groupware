-- [확인용] SELECT WORD, RESERVED FROM information_schema.KEYWORDS WHERE WORD IN ('ROLE', 'ROLE_NAME', 'PERMISSION');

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

-- [확인용] SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'groupware' AND TABLE_NAME = 'account' AND COLUMN_NAME = 'login_eligibility_changed_at';


-- [확인용] SELECT COLUMN_COMMENT FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = 'groupware' AND TABLE_NAME = 'account' AND COLUMN_NAME = 'login_eligibility_changed_at';