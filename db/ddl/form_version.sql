CREATE TABLE form_version (
	form_version_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	form_id BIGINT NOT NULL,
	form_version_number INT NOT NULL,
	form_name VARCHAR(100) NOT NULL,
	template MEDIUMTEXT NOT NULL,
	retention_years INT NULL,
	disclosure_scope_type VARCHAR(30) NOT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	-- UNIQUE KEY (form_id FK의 인덱스를 겸함 -> mysql 인덱스 생성 규칙 | FK를 만들 때 MySQL은 FK 컬럼(form_id)이 맨 앞에 오는 인덱스가 이미 있는지 확인 후 있으면: 그 인덱스를 그대로 없으면 FK 이름으로 인덱스를 자동 생성)
	UNIQUE KEY ux_form_version_number (form_id, form_version_number),
	-- CHECK
	CONSTRAINT ck_form_version_name CHECK (form_name = TRIM(form_name)),
	CONSTRAINT ck_form_version_template CHECK (JSON_VALID(template)),
	CONSTRAINT ck_form_version_retention_years CHECK (retention_years >= 1),
	CONSTRAINT ck_form_version_disclosure_scope_type CHECK (disclosure_scope_type IN ('ALL','DEPARTMENT','PRIVATE')),
	CONSTRAINT ck_form_version_not_empty CHECK (form_name <> '')
) ENGINE = InnoDB;

-- FK
ALTER TABLE form_version
ADD CONSTRAINT fk_form_version_form FOREIGN KEY (form_id) REFERENCES form (form_id),
ADD CONSTRAINT fk_form_version_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);


GRANT INSERT ON groupware.form_version TO 'GW_APP'@'%';

-- [확인용] show tables;