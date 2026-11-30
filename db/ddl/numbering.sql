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
	-- UNIQUE: 번호를 받을 때 이 세 컬럼을 모두 = 로 찾음(그래야 그 레코드에만 락)
	UNIQUE KEY ux_numbering_key (numbering_type, scope_id, period_year),
	-- CHECK (문자열 컬럼은 CHECK IN이 걸린 numbering_type 하나라 not_empty는 두지 않음)
	CONSTRAINT ck_numbering_type CHECK (numbering_type IN ('DOCUMENT_REGISTRATION')),
	CONSTRAINT ck_numbering_scope_id CHECK (scope_id >= 0),
	CONSTRAINT ck_numbering_period_year CHECK (period_year = 0 OR period_year BETWEEN 1000 AND 9999),
	CONSTRAINT ck_numbering_next_number CHECK (next_number >= 1)
) ENGINE = InnoDB;

ALTER TABLE numbering
ADD CONSTRAINT fk_numbering_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_numbering_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

-- SELECT는 스키마 단위로 이미 있음. 키 세 컬럼은 고칠 수 없게 컬럼 단위 UPDATE. DELETE 없음
GRANT INSERT, UPDATE (next_number, updated_at, updated_by) ON groupware.numbering TO 'GW_APP'@'%';

-- [확인용] show tables;