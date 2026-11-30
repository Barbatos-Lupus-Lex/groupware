CREATE TABLE document_view_log (
	document_view_log_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_id BIGINT NOT NULL,
	submission_round INT NOT NULL,
	view_route_type VARCHAR(30) NOT NULL,
	view_action_type VARCHAR(30) NOT NULL,
	access_basis_type VARCHAR(30) NOT NULL,
	role_activation_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
    -- CHECK
	CONSTRAINT ck_document_view_log_route_type CHECK (view_route_type IN ('NORMAL', 'ADMIN', 'TERMINATED_EMPLOYEE_DATA')),
	CONSTRAINT ck_document_view_log_action_type CHECK (view_action_type IN ('VIEW', 'DOWNLOAD')),
	CONSTRAINT ck_document_view_log_basis_type CHECK (access_basis_type IN ('DRAFTER', 'APPROVAL_LINE', 'PROXY', 'REFERENCE', 'RECEPTION', 'CIRCULATION', 'DISCLOSURE_DEPARTMENT', 'DISCLOSURE_ALL', 'ADMIN_JIT', 'COMPANY_HEAD')),
	CONSTRAINT ck_document_view_log_admin CHECK ((role_activation_id IS NOT NULL) = (view_route_type IN ('ADMIN', 'TERMINATED_EMPLOYEE_DATA'))),
	CONSTRAINT ck_document_view_log_admin_basis CHECK ((access_basis_type = 'ADMIN_JIT') = (view_route_type IN ('ADMIN', 'TERMINATED_EMPLOYEE_DATA')))
) ENGINE = InnoDB;

ALTER TABLE document_view_log ADD CONSTRAINT fk_document_view_log_document_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round);
ALTER TABLE document_view_log ADD CONSTRAINT fk_document_view_log_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);
GRANT INSERT ON groupware.document_view_log TO 'GW_APP'@'%';
