CREATE TABLE appointment (
	appointment_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	employee_id BIGINT NOT NULL,
	appointment_type VARCHAR(30) NOT NULL,
	effective_date DATE NOT NULL,
	reason VARCHAR(1000) NOT NULL,
	basis_document_no VARCHAR(30) NULL,
	self_related CHAR(1) NOT NULL,
	canceled_at DATETIME(6) NULL,
	canceled_by BIGINT NULL,
	cancel_reason VARCHAR(1000) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
	-- UNIQUE KEY / INDEX
	UNIQUE KEY ux_appointment_company_opening ((CASE WHEN appointment_type = 'COMPANY_OPENING' THEN 1 END)),
	KEY ix_appointment_effective_date (effective_date),
	CONSTRAINT ck_appointment_type CHECK (appointment_type IN ('COMPANY_OPENING','HIRE','REASSIGNMENT','ABSENCE','RETURN_FROM_ABSENCE','TERMINATION')),
	CONSTRAINT ck_appointment_self_related CHECK (self_related IN ('Y','N')),
	CONSTRAINT ck_appointment_canceled CHECK ((canceled_at IS NULL) = (canceled_by IS NULL) AND (canceled_by IS NULL) = (cancel_reason IS NULL)), -- 3 컬럼이 서로 다른 상태일 때 쓰기가 안된다.
	CONSTRAINT ck_appointment_canceled_at CHECK (canceled_at >= created_at),
	CONSTRAINT ck_appointment_not_empty CHECK (TRIM(reason) <> '' AND basis_document_no <> '' AND TRIM(cancel_reason) <> '')
)ENGINE = InnoDB;

ALTER TABLE appointment
ADD CONSTRAINT fk_appointment_employee FOREIGN KEY (employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_appointment_canceled_by FOREIGN KEY (canceled_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_appointment_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_appointment_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (canceled_at, canceled_by, cancel_reason, updated_at, updated_by, version) ON groupware.appointment TO 'GW_APP'@'%';


-- [확인용] show tables;
-- [확인용] SHOW INDEX FROM appointment;

-- [확인용] SELECT CONSTRAINT_NAME, COLUMN_NAME, REFERENCED_TABLE_NAME, REFERENCED_COLUMN_NAME
-- [확인용] FROM information_schema.KEY_COLUMN_USAGE
-- [확인용] WHERE TABLE_SCHEMA = 'groupware'
-- [확인용]   AND TABLE_NAME = 'appointment'
-- [확인용]   AND REFERENCED_TABLE_NAME IS NOT NULL
-- [확인용] ORDER BY CONSTRAINT_NAME;