CREATE TABLE role_grant (
	role_grant_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	account_id BIGINT NOT NULL,
	role_id BIGINT NOT NULL,
	grant_type VARCHAR(30) NOT NULL,
	start_at DATETIME(6) NOT NULL,
	reason VARCHAR(1000) NOT NULL,
	revoked_at DATETIME(6) NULL,
	revoked_by BIGINT NULL,
	revoke_reason VARCHAR(1000) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
    -- UNIQUE
	UNIQUE KEY ux_role_grant_active ((CASE WHEN revoked_at IS NULL THEN account_id END), (CASE WHEN revoked_at IS NULL THEN role_id END)),
	UNIQUE KEY ux_role_grant_id_account (role_grant_id, account_id),
    -- CHECK
	CONSTRAINT ck_role_grant_type CHECK (grant_type IN ('NORMAL', 'SOLE_ADMIN_SELF')),
	CONSTRAINT ck_role_grant_reason CHECK (TRIM(reason) <> ''),
	CONSTRAINT ck_role_grant_revoke_reason CHECK (revoke_reason IS NULL OR TRIM(revoke_reason) <> ''),
	CONSTRAINT ck_role_grant_self CHECK ((created_by = account_id) = (grant_type = 'SOLE_ADMIN_SELF')),
	CONSTRAINT ck_role_grant_no_backdate CHECK (start_at >= created_at),
	CONSTRAINT ck_role_grant_revoke CHECK ((revoked_at IS NULL) = (revoked_by IS NULL) AND (revoked_by IS NULL) = (revoke_reason IS NULL)),
	CONSTRAINT ck_role_grant_revoke_after CHECK (revoked_at IS NULL OR revoked_at >= created_at)
) ENGINE = InnoDB;

ALTER TABLE role_grant ADD CONSTRAINT fk_role_grant_account FOREIGN KEY (account_id) REFERENCES account (account_id);
ALTER TABLE role_grant ADD CONSTRAINT fk_role_grant_role FOREIGN KEY (role_id) REFERENCES role (role_id);
ALTER TABLE role_grant ADD CONSTRAINT fk_role_grant_revoked_by FOREIGN KEY (revoked_by) REFERENCES account (account_id);
ALTER TABLE role_grant ADD CONSTRAINT fk_role_grant_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);
ALTER TABLE role_grant ADD CONSTRAINT fk_role_grant_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (revoked_at, revoked_by, revoke_reason, updated_at, updated_by, version) ON groupware.role_grant TO 'GW_APP'@'%';
