CREATE TABLE form (
	form_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	form_code VARCHAR(20) NOT NULL,
	active CHAR(1) NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
	-- UNIQUE KEY
	UNIQUE KEY ux_form_code (form_code),
	-- CHECK
	CONSTRAINT ck_form_code_upper CHECK (form_code = UPPER(TRIM(form_code))),
	CONSTRAINT ck_form_active CHECK (active IN ('Y','N')),
	CONSTRAINT ck_form_not_empty CHECK (form_code <> '')
) ENGINE = InnoDB;

-- FK
ALTER TABLE form
ADD CONSTRAINT fk_form_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_form_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (active, updated_at, updated_by, version) ON groupware.form TO 'GW_APP'@'%';
