CREATE TABLE document_reception_resend_request (
	document_reception_resend_request_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	returned_reception_id BIGINT NOT NULL,        -- 반송된 문서 수신
	recipient_department_id BIGINT NOT NULL,      -- 새 수신처 부서
	recipient_employee_id BIGINT NULL,            -- 비면 부서 수신
	reason VARCHAR(1000) NULL,                    -- 요청 사유(선택)
	resend_status VARCHAR(30) NOT NULL,
	approver_employee_id BIGINT NULL,             -- 승인·반려한 기안 부서장
	processed_at DATETIME(6) NULL,                -- 승인·반려한 때
	new_reception_id BIGINT NULL,                 -- 승인으로 만든 새 문서 수신
	created_at DATETIME(6) NOT NULL,              -- 요청 시각
	created_by BIGINT NOT NULL,                   -- 요청한 계정
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	-- UNIQUE: 반송 하나에 승인 대기·승인된 요청은 하나
	UNIQUE KEY ux_document_reception_resend_request_active ((CASE WHEN resend_status IN ('REQUESTED', 'APPROVED') THEN returned_reception_id END)),
	-- UNIQUE: 새 수신 하나는 요청 하나에서만 생김.
	UNIQUE KEY ux_document_reception_resend_request_new_reception (new_reception_id),
	-- check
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


