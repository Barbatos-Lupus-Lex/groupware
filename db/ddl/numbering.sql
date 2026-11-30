CREATE TABLE numbering (
	numbering_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	numbering_type VARCHAR(30) NOT NULL,
	scope_id BIGINT NOT NULL,
	period_year INT NOT NULL,
	next_number INT NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	-- UNIQUE
	UNIQUE KEY ux_numbering_key (numbering_type, scope_id, period_year),
	-- CHECK
	CONSTRAINT ck_numbering_type CHECK (numbering_type IN ('DOCUMENT_REGISTRATION')),
	CONSTRAINT ck_numbering_scope_id CHECK (scope_id >= 0),
	CONSTRAINT ck_numbering_period_year CHECK (period_year = 0 OR period_year BETWEEN 1000 AND 9999),
	CONSTRAINT ck_numbering_next_number CHECK (next_number >= 1)
) ENGINE = InnoDB;

ALTER TABLE numbering
ADD CONSTRAINT fk_numbering_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_numbering_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (next_number, updated_at, updated_by) ON groupware.numbering TO 'GW_APP'@'%';
