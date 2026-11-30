CREATE TABLE account(
	account_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	account_type VARCHAR(30) NOT NULL,
	employee_id BIGINT NULL,
	login_id VARCHAR(50) NOT NULL,
	password_hash VARCHAR(255) NULL,
	recovery_code_hash VARCHAR(255) NULL,
	temporary_password_expires_at DATETIME(6) NULL,
	failed_login_count INT NOT NULL,
	unlock_at DATETIME(6) NULL,
	locked_at DATETIME(6) NULL,
	login_eligibility_changed_at DATETIME(6) NULL,
	created_by BIGINT NOT NULL,
	created_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	version INT NOT NULL,
	UNIQUE KEY ux_account_system ((CASE WHEN account_type = 'SYSTEM' THEN 1 END)),
	UNIQUE KEY ux_account_emergency ((CASE WHEN account_type = 'EMERGENCY' THEN 1 END)),
	CONSTRAINT ux_account_login_id UNIQUE (login_id), -- UNIQUE KEY ux_account_login_id (login_id)로도 작성할 수 있다. -> 이 2가지 방법으로 작성하면 유니크 키에도 이름을 부여할 수 있다.
	CONSTRAINT ux_account_employee UNIQUE (employee_id),
	CONSTRAINT ck_account_type CHECK (account_type IN ('REGULAR', 'EMERGENCY','SYSTEM')),
	CONSTRAINT ck_account_login_id_lower CHECK (login_id = LOWER(login_id)),
	CONSTRAINT ck_account_employee CHECK ((account_type = 'REGULAR' AND employee_id IS NOT NULL) OR (account_type <> 'REGULAR' AND employee_id IS NULL)),
	CONSTRAINT ck_account_secret CHECK ((account_type = 'REGULAR' AND password_hash  IS NOT NULL AND recovery_code_hash IS NULL) 
									OR (account_type = 'EMERGENCY' AND password_hash IS NOT NULL AND recovery_code_hash  IS NOT NULL)
									OR (account_type = 'SYSTEM' AND password_hash IS NULL AND recovery_code_hash IS NULL)),								
	CONSTRAINT ck_account_not_empty CHECK (login_id <> '' AND (password_hash <> '') AND (recovery_code_hash <> '')),
	CONSTRAINT fk_account_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
	CONSTRAINT fk_account_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id)
) ENGINE = InnoDB;

GRANT INSERT, UPDATE ON groupware.account TO 'GW_APP'@'%';

-- [확인용] SHOW CREATE TABLE account;

-- [확인용] SHOW INDEX FROM account;

-- [확인용] SHOW GRANTS;

-- [확인용] SELECT * FROM account;

-- [확인용] SELECT COUNT(*) FROM account;

-- [확인용] DROP TABLE account;