CREATE TABLE document_reception (
	document_reception_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_id BIGINT NOT NULL,                     -- 결재가 끝난 원문
	recipient_department_id BIGINT NOT NULL,
	recipient_employee_id BIGINT NULL,               -- 비면 부서 수신
	recipient_department_name VARCHAR(100) NOT NULL, -- 만들 때 복사(P5)
	reception_status VARCHAR(30) NOT NULL,
	handler_employee_id BIGINT NULL,                 -- 접수 전에는 비어 있음
	acceptance_no VARCHAR(120) NULL,                 -- 처음 접수 때 붙고 그대로
	created_at DATETIME(6) NOT NULL,                 -- 도착 시각(결재가 끝난 순간)
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
	-- UNIQUE: 한 문서를 같은 받는 곳에 한 번(재발송은 다른 받는 곳으로만, SFR-RCV-008)
	UNIQUE KEY ux_document_reception_target (document_id, recipient_department_id, (COALESCE(recipient_employee_id, 0))),
	-- UNIQUE: 접수번호는 하나(비어 있는 것끼리는 막지 않음)
	UNIQUE KEY ux_document_reception_acceptance_no (acceptance_no),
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


