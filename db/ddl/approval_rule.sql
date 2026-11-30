CREATE TABLE approval_rule (
	approval_rule_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	form_id BIGINT NOT NULL,
	rule_condition_type VARCHAR(30) NOT NULL,
	condition_min_value DECIMAL(15,2) NULL,
	condition_max_value DECIMAL(15,2) NULL,
	final_approval_department_type VARCHAR(30) NOT NULL,
	start_date DATE NOT NULL,
	end_date DATE NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
	-- INDEX
	KEY ix_approval_rule_form (form_id, start_date),
	-- CHECK
	CONSTRAINT ck_approval_rule_condition_type CHECK (rule_condition_type IN ('NONE','DAYS','AMOUNT')),
	CONSTRAINT ck_approval_rule_condition CHECK ((rule_condition_type = 'NONE') = (condition_min_value IS NULL) AND (rule_condition_type <> 'NONE' OR condition_max_value IS NULL)),
	CONSTRAINT ck_approval_rule_min_value CHECK (condition_min_value >= 0),
	CONSTRAINT ck_approval_rule_range CHECK (condition_max_value > condition_min_value),
	CONSTRAINT ck_approval_rule_final_approval_department_type CHECK (final_approval_department_type IN ('COMPANY','DIVISION','OFFICE','TEAM')),
	CONSTRAINT ck_approval_rule_date_range CHECK (end_date >= start_date)
) ENGINE = InnoDB;

ALTER TABLE approval_rule
ADD CONSTRAINT fk_approval_rule_form FOREIGN KEY (form_id) REFERENCES form (form_id),
ADD CONSTRAINT fk_approval_rule_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_approval_rule_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (end_date, updated_at, updated_by, version) ON groupware.approval_rule TO 'GW_APP'@'%';

-- [확인용] show tables;