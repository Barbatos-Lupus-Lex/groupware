CREATE TABLE document_history (
    document_history_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    document_id BIGINT NOT NULL,
    submission_round INT NOT NULL,
    step INT NULL,
    document_event_type VARCHAR(30) NOT NULL,
    business_actor_employee_id BIGINT NOT NULL,
    session_login_history_id BIGINT NOT NULL,
    reason VARCHAR(1000) NULL,
    content_hash VARCHAR(64) NULL,
    created_at DATETIME(6) NOT NULL,
    created_by BIGINT NOT NULL,

     KEY ix_document_history_document (document_id, created_at),
     KEY ix_document_history_approval_line (document_id, submission_round, step),

     CONSTRAINT ck_document_history_event_type CHECK (document_event_type IN ('SUBMITTED','APPROVED','FINAL_APPROVED','REJECTED','WITHDRAWN','RESUBMITTED')),
     CONSTRAINT ck_document_history_step CHECK ((document_event_type IN ('APPROVED','FINAL_APPROVED','REJECTED')) = (step IS NOT NULL)),
     CONSTRAINT ck_document_history_resubmitted_round CHECK (document_event_type <> 'RESUBMITTED' OR submission_round >= 2),
     CONSTRAINT ck_document_history_content_hash CHECK (content_hash REGEXP '^[0-9a-f]{64}$'),
     CONSTRAINT ck_document_history_content_hash_event CHECK ((document_event_type IN ('SUBMITTED','RESUBMITTED','FINAL_APPROVED')) = (content_hash IS NOT NULL)),
     CONSTRAINT ck_document_history_not_empty CHECK (reason <> '')
) ENGINE = InnoDB;

ALTER TABLE document_history
    ADD CONSTRAINT fk_document_history_document FOREIGN KEY (document_id) REFERENCES document (document_id),
    ADD CONSTRAINT fk_document_history_document_version FOREIGN KEY (document_id, submission_round) REFERENCES document_version (document_id, submission_round),
    ADD CONSTRAINT fk_document_history_approval_line FOREIGN KEY (document_id, submission_round, step) REFERENCES approval_line (document_id, submission_round, step),
    ADD CONSTRAINT fk_document_history_business_actor_employee FOREIGN KEY (business_actor_employee_id) REFERENCES employee (employee_id),
    ADD CONSTRAINT fk_document_history_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.document_history TO 'GW_APP'@'%';
