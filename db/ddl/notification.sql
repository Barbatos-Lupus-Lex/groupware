CREATE TABLE notification (
	notification_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	recipient_account_id BIGINT NOT NULL,
	notification_type VARCHAR(30) NOT NULL,
	target_table_type VARCHAR(30) NULL,
	target_row_id BIGINT NULL,
	visible_at DATETIME(6) NOT NULL,
	read_at DATETIME(6) NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	INDEX ix_notification_recipient (recipient_account_id, visible_at),
    -- CHECK
	CONSTRAINT ck_notification_type CHECK (notification_type IN ('DOCUMENT_COMPLETED', 'REFERENCE_ASSIGNED', 'PROXY_ASSIGNED', 'ACTING_ASSIGNED', 'REORGANIZATION_APPLIED', 'MORNING_SUMMARY', 'ROLE_GRANTED', 'ROLE_REVOKED', 'ROLE_PERMISSION_CHANGED')),
	CONSTRAINT ck_notification_target_table CHECK (target_table_type IN ('DOCUMENT', 'PROXY_ASSIGNMENT', 'ACTING_ASSIGNMENT', 'REORGANIZATION', 'ROLE_GRANT', 'ROLE')),
	CONSTRAINT ck_notification_target CHECK ((target_table_type IS NULL) = (target_row_id IS NULL)),
	CONSTRAINT ck_notification_target_match CHECK (((target_table_type <=> 'DOCUMENT') = (notification_type IN ('DOCUMENT_COMPLETED', 'REFERENCE_ASSIGNED'))) AND ((target_table_type <=> 'PROXY_ASSIGNMENT') = (notification_type = 'PROXY_ASSIGNED')) AND ((target_table_type <=> 'ACTING_ASSIGNMENT') = (notification_type = 'ACTING_ASSIGNED')) AND ((target_table_type <=> 'REORGANIZATION') = (notification_type = 'REORGANIZATION_APPLIED')) AND ((target_table_type <=> 'ROLE_GRANT') = (notification_type IN ('ROLE_GRANTED', 'ROLE_REVOKED'))) AND ((target_table_type <=> 'ROLE') = (notification_type = 'ROLE_PERMISSION_CHANGED'))),
	CONSTRAINT ck_notification_visible CHECK (visible_at >= created_at),
	CONSTRAINT ck_notification_read_after CHECK (read_at IS NULL OR read_at >= visible_at)
) ENGINE = InnoDB;

ALTER TABLE notification ADD CONSTRAINT fk_notification_recipient FOREIGN KEY (recipient_account_id) REFERENCES account (account_id);
ALTER TABLE notification ADD CONSTRAINT fk_notification_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (read_at) ON groupware.notification TO 'GW_APP'@'%';

