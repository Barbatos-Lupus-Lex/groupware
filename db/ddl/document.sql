-- gw-dev · GW_OWNER 창
-- document(문서) — 테이블 정의서 DOCUMENT 절(X27·T1·T3), 설계 결정 13-19 ⑫·⑲·⑳, 작성자 결정 2026-11-29(FK 나중·네 칸 묶음·제목 TRIM·칸 단위 UPDATE·전사결재함 인덱스는 측정 뒤)

CREATE TABLE document (
	document_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_status VARCHAR(30) NOT NULL,
	form_version_id BIGINT NOT NULL,
	title VARCHAR(200) NOT NULL,
	drafter_employee_id BIGINT NOT NULL,
	draft_department_id BIGINT NULL,
	managing_department_id BIGINT NULL,
	current_handler_employee_id BIGINT NULL,
	disclosure_scope_type VARCHAR(30) NOT NULL,
	urgent CHAR(1) NOT NULL,
	submission_round INT NULL,
	working_content MEDIUMTEXT NULL,
	working_saved_at DATETIME(6) NULL,
	last_submitted_at DATETIME(6) NULL,
	document_no VARCHAR(30) NULL,
	completed_at DATETIME(6) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
	-- UNIQUE KEY / INDEX (drafter·managing FK의 인덱스를 겸함, M8). 전사결재함 ix_document_disclosure_scope는 측정 뒤 더함(리팩토링 문서)
	UNIQUE KEY ux_document_no (document_no),
	KEY ix_document_drafter (drafter_employee_id, last_submitted_at),
	KEY ix_document_managing_department (managing_department_id, completed_at),
	-- CHECK
	CONSTRAINT ck_document_status CHECK (document_status IN ('DRAFT','IN_PROGRESS','COMPLETED','REJECTED')),
	CONSTRAINT ck_document_title CHECK (title = TRIM(title)),
	CONSTRAINT ck_document_disclosure_scope_type CHECK (disclosure_scope_type IN ('ALL','DEPARTMENT','PRIVATE')),
	CONSTRAINT ck_document_urgent CHECK (urgent IN ('Y','N')),
	CONSTRAINT ck_document_submission_round CHECK (submission_round >= 1),
	CONSTRAINT ck_document_working_content CHECK (JSON_VALID(working_content)),
	CONSTRAINT ck_document_submitted_together CHECK ((draft_department_id IS NULL) = (managing_department_id IS NULL) AND (draft_department_id IS NULL) = (submission_round IS NULL) AND (draft_department_id IS NULL) = (last_submitted_at IS NULL)),
	CONSTRAINT ck_document_submitted_status CHECK (document_status = 'DRAFT' OR submission_round IS NOT NULL),
	CONSTRAINT ck_document_completed CHECK (document_status <> 'COMPLETED' OR (document_no IS NOT NULL AND completed_at IS NOT NULL)),
	CONSTRAINT ck_document_not_empty CHECK (title <> '' AND document_no <> '')
) ENGINE = InnoDB;

-- FK는 모두 다른 테이블을 가리키므로 ALTER (13-19 ⑫ B). ON DELETE·ON UPDATE 없음
ALTER TABLE document
ADD CONSTRAINT fk_document_form_version FOREIGN KEY (form_version_id) REFERENCES form_version (form_version_id),
ADD CONSTRAINT fk_document_drafter_employee FOREIGN KEY (drafter_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_draft_department FOREIGN KEY (draft_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_document_managing_department FOREIGN KEY (managing_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_document_current_handler_employee FOREIGN KEY (current_handler_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_document_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

-- [나중에 실행] 문서 → 지금 회차의 버전 (확정 T1, 작성자 결정 2026-11-29 (가))
-- 언제 주석을 푸나: document_version 테이블을 PRIMARY KEY (document_id, submission_round)로 만든 뒤.
--   (부모 쪽 두 칸이 PK나 UNIQUE가 아니면 MySQL 8.4 이후 ERROR 6125. document_version은 이 두 칸이 PK라 따로 UNIQUE가 필요 없음, 확정 A2·T1)
-- 풀기 전에 확인: SELECT COUNT(*) FROM document WHERE submission_round IS NOT NULL; 이 0이어야 함
--   (회차가 채워진 문서가 남아 있으면 그 버전이 없어 ERROR 1452로 FK가 걸리지 않음)
-- 이 문장은 document_version.sql에도 옮겨 적어, 그 파일을 실행할 때 함께 실행함
-- ALTER TABLE document
-- ADD CONSTRAINT fk_document_current_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round);

-- 바뀌지 않는 칸(document_id, drafter_employee_id, created_at, created_by)은 UPDATE 권한에서 뺌
GRANT INSERT, UPDATE (document_status, form_version_id, title, draft_department_id, managing_department_id, current_handler_employee_id, disclosure_scope_type, urgent, submission_round, working_content, working_saved_at, last_submitted_at, document_no, completed_at, updated_at, updated_by, version) ON groupware.document TO 'GW_APP'@'%';