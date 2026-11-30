CREATE TABLE document_reception_circulation (
	document_reception_circulation_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_reception_id BIGINT NOT NULL,
	target_employee_id BIGINT NOT NULL,           -- 공람 대상 사원
	confirmed_at DATETIME(6) NULL,                -- 비면 아직 안 봄
	created_at DATETIME(6) NOT NULL,              -- 지정 시각
	created_by BIGINT NOT NULL,                   -- 지정한 계정(담당자)
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	-- UNIQUE: 같은 수신에 같은 사람을 두 번 지정하지 않음. 수신 FK도 이 인덱스가 받침
	UNIQUE KEY ux_document_reception_circulation_target (document_reception_id, target_employee_id)
) ENGINE = InnoDB;

ALTER TABLE document_reception_circulation
ADD CONSTRAINT fk_document_reception_circulation_reception FOREIGN KEY (document_reception_id) REFERENCES document_reception (document_reception_id),
ADD CONSTRAINT fk_document_reception_circulation_target FOREIGN KEY (target_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_circulation_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_document_reception_circulation_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (confirmed_at, updated_at, updated_by) ON groupware.document_reception_circulation TO 'GW_APP'@'%';