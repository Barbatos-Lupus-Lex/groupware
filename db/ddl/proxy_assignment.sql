CREATE TABLE proxy_assignment (
	proxy_assignment_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	original_approver_employee_id BIGINT NOT NULL,
	proxy_employee_id BIGINT NOT NULL,
	start_at DATETIME(6) NOT NULL,
	end_at DATETIME(6) NOT NULL,
	canceled_at DATETIME(6) NULL,
	canceled_by BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
	INDEX ix_proxy_assignment_original_approver (original_approver_employee_id, start_at),
	CONSTRAINT ck_proxy_assignment_not_self CHECK (original_approver_employee_id <> proxy_employee_id),
	CONSTRAINT ck_proxy_assignment_period CHECK (end_at > start_at),
	CONSTRAINT ck_proxy_assignment_no_backdate CHECK (start_at >= created_at),
	CONSTRAINT ck_proxy_assignment_cancel CHECK ((canceled_at IS NULL) = (canceled_by IS NULL)),
	CONSTRAINT ck_proxy_assignment_cancel_after CHECK (canceled_at IS NULL OR canceled_at >= created_at)
) ENGINE = InnoDB;

ALTER TABLE proxy_assignment ADD CONSTRAINT fk_proxy_assignment_original_approver FOREIGN KEY (original_approver_employee_id) REFERENCES employee (employee_id);

ALTER TABLE proxy_assignment ADD CONSTRAINT fk_proxy_assignment_proxy_employee FOREIGN KEY (proxy_employee_id) REFERENCES employee (employee_id);

ALTER TABLE proxy_assignment ADD CONSTRAINT fk_proxy_assignment_canceled_by FOREIGN KEY (canceled_by) REFERENCES account (account_id);

ALTER TABLE proxy_assignment ADD CONSTRAINT fk_proxy_assignment_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

ALTER TABLE proxy_assignment ADD CONSTRAINT fk_proxy_assignment_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);

GRANT INSERT, UPDATE (canceled_at, canceled_by, updated_at, updated_by, version) ON groupware.proxy_assignment TO 'GW_APP'@'%';
