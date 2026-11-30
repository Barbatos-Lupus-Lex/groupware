CREATE TABLE document_reference (
	document_reference_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_id BIGINT NOT NULL,
	submission_round INT NOT NULL,
	reference_employee_id BIGINT NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
    -- UNIQUE
	UNIQUE KEY ux_document_reference_target (document_id, submission_round, reference_employee_id)
) ENGINE = InnoDB;

ALTER TABLE document_reference ADD CONSTRAINT fk_document_reference_document_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round);
ALTER TABLE document_reference ADD CONSTRAINT fk_document_reference_employee FOREIGN KEY (reference_employee_id) REFERENCES employee (employee_id);
ALTER TABLE document_reference ADD CONSTRAINT fk_document_reference_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.document_reference TO 'GW_APP'@'%';
