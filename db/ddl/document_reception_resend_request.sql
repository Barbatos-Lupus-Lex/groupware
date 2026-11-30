CREATE TABLE document_reception_resend_request (
	document_reception_resend_request_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	returned_reception_id BIGINT NOT NULL,
	recipient_department_id BIGINT NOT NULL,
	recipient_employee_id BIGINT NULL,
	reason VARCHAR(1000) NULL,
	resend_status VARCHAR(30) NOT NULL,
	approver_employee_id BIGINT NULL,
	processed_at DATETIME(6) NULL,
	new_reception_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	-- UNIQUE
	UNIQUE KEY ux_document_reception_resend_request_active ((CASE WHEN resend_status IN ('REQUESTED', 'APPROVED') THEN returned_reception_id END)),
	UNIQUE KEY ux_document_reception_resend_request_new_reception (new_reception_id),
	-- CHECK
	CONSTRAINT ck_document_reception_resend_request_status CHECK (resend_status IN ('REQUESTED', 'APPROVED', 'REJECTED')),
	CONSTRAINT ck_document_reception_resend_request_processed CHECK (((resend_status = 'REQUESTED') = (approver_employee_id IS NULL)) AND ((resend_status = 'REQUESTED') = (processed_at IS NULL))),
	CONSTRAINT ck_document_reception_resend_request_approved CHECK ((resend_status = 'APPROVED') = (new_reception_id IS NOT NULL)),
	CONSTRAINT ck_document_reception_resend_request_not_empty CHECK (reason <> '')
) ENGINE = InnoDB;

ALTER TABLE document_reception_resend_request
ADD CONSTRAINT fk_document_reception_resend_request_returned_reception FOREIGN KEY (returned_reception_id) REFERENCES document_reception (document_reception_id),
ADD CONSTRAINT fk_document_reception_resend_request_new_reception FOREIGN KEY (new_reception_id) REFERENCES document_reception (document_reception_id),
ADD CONSTRAINT fk_document_reception_resend_request_recipient_department FOREIGN KEY (recipient_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_document_reception_resend_request_recipient_employee FOREIGN KEY (recipient_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_resend_request_approver FOREIGN KEY (approver_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_resend_request_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_document_reception_resend_request_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (resend_status, approver_employee_id, processed_at, new_reception_id, updated_at, updated_by) ON groupware.document_reception_resend_request TO 'GW_APP'@'%';


