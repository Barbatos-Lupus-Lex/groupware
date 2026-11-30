CREATE TABLE reorganization (
	reorganization_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	effective_date DATE NOT NULL,
	applied_at DATETIME(6) NULL,
	reason VARCHAR(1000) NOT NULL,
	basis_document_no VARCHAR(30) NULL,
	applied_organization_chart_version BIGINT NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	-- UNIQUE KEY LINE
	UNIQUE KEY ux_reorganization_applied_organization_chart_version (applied_organization_chart_version),
	-- CONSTRAINT CHECK LINE
	CONSTRAINT ck_reorganization_effective_date CHECK (effective_date >= CAST(created_at AS DATE)),
	CONSTRAINT ck_reorganization_applied_organization_chart_version CHECK (applied_organization_chart_version >= 1),
	CONSTRAINT ck_reorganization_applied_at CHECK (applied_at >= created_at),
	CONSTRAINT ck_reorganization_applied_date CHECK (CAST(applied_at AS DATE) >= effective_date),
	-- CONSTRAINT COMMON CHECK LINE
	CONSTRAINT ck_reorganization_not_empty CHECK (TRIM(reason) <> '' AND basis_document_no <> '')
)ENGINE = InnoDB;

ALTER TABLE reorganization
ADD CONSTRAINT fk_reorganization_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (applied_at) ON groupware.reorganization TO 'GW_APP'@'%';

-- [확인용] SHOW TABLES;
-- [확인용] SHOW INDEX FROM department;

-- [확인용] DELETE FROM reorganization;
-- [확인용] SELECT COUNT(*) FROM reorganization;