CREATE TABLE document_reception (
	document_reception_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_id BIGINT NOT NULL,
	recipient_department_id BIGINT NOT NULL,
	recipient_employee_id BIGINT NULL,
	recipient_department_name VARCHAR(100) NOT NULL,
	reception_status VARCHAR(30) NOT NULL,
	handler_employee_id BIGINT NULL,
	acceptance_no VARCHAR(120) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
	-- UNIQUE
	UNIQUE KEY ux_document_reception_target (document_id, recipient_department_id, (COALESCE(recipient_employee_id, 0))),
	UNIQUE KEY ux_document_reception_acceptance_no (acceptance_no),
    -- CHECK
	CONSTRAINT ck_document_reception_status CHECK (reception_status IN ('PENDING', 'ACCEPTED', 'RETURNED')),
	CONSTRAINT ck_document_reception_accepted CHECK (reception_status <> 'ACCEPTED' OR (handler_employee_id IS NOT NULL AND acceptance_no IS NOT NULL)),
	CONSTRAINT ck_document_reception_not_empty CHECK (recipient_department_name <> '' AND acceptance_no <> '')
) ENGINE = InnoDB;

ALTER TABLE document_reception
ADD CONSTRAINT fk_document_reception_document FOREIGN KEY (document_id) REFERENCES document (document_id),
ADD CONSTRAINT fk_document_reception_recipient_department FOREIGN KEY (recipient_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_document_reception_recipient_employee FOREIGN KEY (recipient_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_handler FOREIGN KEY (handler_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_document_reception_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (reception_status, handler_employee_id, acceptance_no, updated_at, updated_by, version) ON groupware.document_reception TO 'GW_APP'@'%';


