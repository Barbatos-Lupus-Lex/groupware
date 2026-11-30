CREATE TABLE login_history (
	login_history_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	account_id BIGINT NULL,
	login_event_type VARCHAR(30) NOT NULL,
	login_failure_type VARCHAR(30) NULL,
	session_login_history_id BIGINT NULL,
	ip_address VARCHAR(45) NULL,
	actual_user_employee_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	INDEX ix_login_history_created_at (created_at),
	INDEX ix_login_history_account (account_id, created_at),
    -- CHECK
	CONSTRAINT ck_login_history_event_type CHECK (login_event_type IN ('SUCCESS', 'FAILURE', 'LOGOUT', 'TIMEOUT', 'FORCED_END')),
	CONSTRAINT ck_login_history_failure_type CHECK (login_failure_type IN ('UNKNOWN_ID', 'WRONG_PASSWORD', 'WRONG_RECOVERY_CODE', 'LOCKED', 'TERMINATED', 'NOT_YET_JOINED', 'SYSTEM_ACCOUNT')),
	CONSTRAINT ck_login_history_failure CHECK ((login_failure_type IS NOT NULL) = (login_event_type = 'FAILURE')),
	CONSTRAINT ck_login_history_unknown_id CHECK ((account_id IS NULL) = (login_failure_type <=> 'UNKNOWN_ID')),
	CONSTRAINT ck_login_history_session CHECK ((session_login_history_id IS NOT NULL) = (login_event_type IN ('LOGOUT', 'TIMEOUT', 'FORCED_END'))),
	CONSTRAINT ck_login_history_ip CHECK ((ip_address IS NULL) = (login_event_type = 'TIMEOUT')),
	CONSTRAINT ck_login_history_actual_user CHECK (actual_user_employee_id IS NULL OR login_event_type = 'SUCCESS'),
	CONSTRAINT ck_login_history_not_empty CHECK (ip_address IS NULL OR ip_address <> '')
) ENGINE = InnoDB;
ALTER TABLE login_history ADD CONSTRAINT fk_login_history_account FOREIGN KEY (account_id) REFERENCES account (account_id);
ALTER TABLE login_history ADD CONSTRAINT fk_login_history_actual_user FOREIGN KEY (actual_user_employee_id) REFERENCES employee (employee_id);

GRANT INSERT ON groupware.login_history TO 'GW_APP'@'%';
