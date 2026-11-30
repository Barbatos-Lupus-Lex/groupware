CREATE TABLE role_activation (
	role_activation_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	role_grant_id BIGINT NOT NULL,
	role_activation_type VARCHAR(30) NOT NULL,
	expires_at DATETIME(6) NULL,
	reason VARCHAR(1000) NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
    -- CHECK
	CONSTRAINT ck_role_activation_type CHECK (role_activation_type IN ('ON', 'EXTEND', 'OFF')),
	CONSTRAINT ck_role_activation_reason CHECK (TRIM(reason) <> ''),
	CONSTRAINT ck_role_activation_expires CHECK ((expires_at IS NOT NULL) = (role_activation_type IN ('ON', 'EXTEND'))),
	CONSTRAINT ck_role_activation_max_hours CHECK (expires_at IS NULL OR (expires_at > created_at AND expires_at <= created_at + INTERVAL 8 HOUR))
) ENGINE = InnoDB;

ALTER TABLE role_activation ADD CONSTRAINT fk_role_activation_role_grant FOREIGN KEY (role_grant_id, created_by) REFERENCES role_grant (role_grant_id, account_id);
ALTER TABLE document_view_log ADD CONSTRAINT fk_document_view_log_role_activation FOREIGN KEY (role_activation_id) REFERENCES role_activation (role_activation_id);
GRANT INSERT ON groupware.role_activation TO 'GW_APP'@'%';
