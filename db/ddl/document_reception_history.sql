CREATE TABLE document_reception_history (
    document_reception_history_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    document_reception_id BIGINT NOT NULL,
    reception_event_type VARCHAR(30) NOT NULL,
    business_actor_employee_id BIGINT NOT NULL,
    session_login_history_id BIGINT NOT NULL,
    handler_employee_id BIGINT NULL,
    reason VARCHAR(1000) NULL,
    created_at DATETIME(6) NOT NULL,
    created_by BIGINT NOT NULL,

    UNIQUE KEY ux_document_reception_history_handed_back ((CASE WHEN reception_event_type = 'HANDED_BACK' THEN document_reception_id END), (CASE WHEN reception_event_type = 'HANDED_BACK' THEN business_actor_employee_id END)),

    CONSTRAINT ck_document_reception_history_event_type CHECK (reception_event_type IN ('ACCEPTED', 'HANDED_BACK', 'ACCEPT_CANCELED', 'RETURNED', 'ADMIN_RETURNED', 'ADMIN_ASSIGNED')),
    CONSTRAINT ck_document_reception_history_reason CHECK (reception_event_type NOT IN ('RETURNED', 'HANDED_BACK', 'ADMIN_RETURNED') OR reason IS NOT NULL),
    CONSTRAINT ck_document_reception_history_handler CHECK ((handler_employee_id IS NOT NULL) = (reception_event_type IN ('ACCEPTED', 'ADMIN_ASSIGNED'))),
    CONSTRAINT ck_document_reception_history_not_empty CHECK (reason <> '')
) ENGINE = InnoDB;

ALTER TABLE document_reception_history
ADD CONSTRAINT fk_document_reception_history_reception FOREIGN KEY (document_reception_id) REFERENCES document_reception (document_reception_id),
ADD CONSTRAINT fk_document_reception_history_business_actor FOREIGN KEY (business_actor_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_history_handler FOREIGN KEY (handler_employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_document_reception_history_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.document_reception_history TO 'GW_APP'@'%';
