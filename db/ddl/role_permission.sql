CREATE TABLE role_permission (
	role_id BIGINT NOT NULL,
	permission_type VARCHAR(30) NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
    -- PK
	PRIMARY KEY (role_id, permission_type),
    -- CHECK
	CONSTRAINT ck_role_permission_type CHECK (permission_type IN ('APPOINTMENT_WRITE', 'REORGANIZATION_APPLY', 'EMPLOYEE_MANAGE', 'ACCOUNT_MANAGE', 'ROLE_MANAGE', 'AUDIT_LOG_READ', 'DOCUMENT_ADMIN', 'TERMINATED_DATA_READ'))
) ENGINE = InnoDB;

ALTER TABLE role_permission ADD CONSTRAINT fk_role_permission_role FOREIGN KEY (role_id) REFERENCES role (role_id);
ALTER TABLE role_permission ADD CONSTRAINT fk_role_permission_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT, DELETE ON groupware.role_permission TO 'GW_APP'@'%';
