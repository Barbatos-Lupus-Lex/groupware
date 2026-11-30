CREATE TABLE document_version (
	document_id BIGINT NOT NULL,
	submission_round INT NOT NULL,
	form_version_id BIGINT NOT NULL,
	content MEDIUMTEXT NOT NULL,
	renderer_version VARCHAR(20) NOT NULL,
	content_hash VARCHAR(64) NOT NULL,
	approval_rule_id BIGINT NOT NULL,
	rule_condition_value DECIMAL(15,2) NULL,
	drafter_name VARCHAR(100) NOT NULL,
	drafter_department_name VARCHAR(100) NOT NULL,
	drafter_grade_name VARCHAR(100) NOT NULL,
	drafter_duty_name VARCHAR(100) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	-- PK: 대리키 없이 문서 안 회차 번호/복합 pk
	PRIMARY KEY (document_id, submission_round),
	-- CHECK
	CONSTRAINT ck_document_version_submission_round CHECK (submission_round >= 1),
	CONSTRAINT ck_document_version_content CHECK (JSON_VALID(content)),
	CONSTRAINT ck_document_version_renderer_version CHECK (renderer_version REGEXP '^R[1-9][0-9]*$'),
	CONSTRAINT ck_document_version_content_hash CHECK (content_hash REGEXP '^[0-9a-f]{64}$'),
	CONSTRAINT ck_document_version_rule_condition_value CHECK (rule_condition_value >= 0),
	CONSTRAINT ck_document_version_not_empty CHECK (drafter_name <> '' AND drafter_department_name <> '' AND drafter_grade_name <> '' AND drafter_duty_name <> '')
) ENGINE = InnoDB;

ALTER TABLE document_version
ADD CONSTRAINT fk_document_version_document FOREIGN KEY (document_id) REFERENCES document (document_id),
ADD CONSTRAINT fk_document_version_form_version FOREIGN KEY (form_version_id) REFERENCES form_version (form_version_id),
ADD CONSTRAINT fk_document_version_approval_rule FOREIGN KEY (approval_rule_id) REFERENCES approval_rule (approval_rule_id),
ADD CONSTRAINT fk_document_version_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

-- document에 미뤄 둔 FK (document.sql의 [나중에 실행], 작성자 결정 2026-11-29 (가))
-- 먼저 확인: 0이어야 함 (회차가 채워진 문서가 있으면 그 버전이 없어 1452)
-- [확인용] SELECT COUNT(*) FROM document WHERE submission_round IS NOT NULL;
ALTER TABLE document
ADD CONSTRAINT fk_document_current_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round);

-- 버전은 고치지 않고 쌓기만 함 (UPDATE 없음 → 고치면 1142). 폐기(T3)의 본문 파기는 폐기 조각에서 GW_OWNER로
GRANT INSERT ON groupware.document_version TO 'GW_APP'@'%';