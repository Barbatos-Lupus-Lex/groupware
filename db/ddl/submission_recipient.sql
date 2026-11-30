CREATE TABLE submission_recipient (
	submission_recipient_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	document_id BIGINT NOT NULL,
	submission_round INT NOT NULL,              -- 이 회차를 올릴 때 고른 수신처
	recipient_department_id BIGINT NOT NULL,    -- 늘 있음. 개인 수신이면 그 사람의 부서
	recipient_employee_id BIGINT NULL,          -- 비면 부서 수신
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	-- UNIQUE: 같은 회차에 같은 받는 곳은 한 번
	UNIQUE KEY ux_submission_recipient_target (document_id, submission_round, recipient_department_id, (COALESCE(recipient_employee_id, 0)))
) ENGINE = InnoDB;

ALTER TABLE submission_recipient
ADD CONSTRAINT fk_submission_recipient_document_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round),
ADD CONSTRAINT fk_submission_recipient_department FOREIGN KEY (recipient_department_id) REFERENCES department (department_id),
ADD CONSTRAINT fk_submission_recipient_employee FOREIGN KEY (recipient_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_submission_recipient_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.submission_recipient TO 'GW_APP'@'%';