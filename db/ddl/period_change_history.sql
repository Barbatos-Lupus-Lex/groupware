CREATE TABLE period_change_history (
	period_change_history_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	department_membership_id BIGINT NULL,
	duty_assignment_id BIGINT NULL,
	absence_period_id BIGINT NULL,
	grade_period_id BIGINT NULL,
	previous_end_date DATE NULL,
	reason VARCHAR(1000) NOT NULL,
	appointment_id BIGINT NULL,
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
    -- CHECK
	CONSTRAINT ck_period_change_history_target CHECK (((department_membership_id IS NOT NULL) + (duty_assignment_id IS NOT NULL) + (absence_period_id IS NOT NULL) + (grade_period_id IS NOT NULL)) = 1),
	CONSTRAINT ck_period_change_history_not_empty CHECK (TRIM(reason) <> '')
) ENGINE = InnoDB;

ALTER TABLE period_change_history ADD CONSTRAINT fk_period_change_history_department_membership FOREIGN KEY (department_membership_id) REFERENCES department_membership (department_membership_id);
ALTER TABLE period_change_history ADD CONSTRAINT fk_period_change_history_duty_assignment FOREIGN KEY (duty_assignment_id) REFERENCES duty_assignment (duty_assignment_id);
ALTER TABLE period_change_history ADD CONSTRAINT fk_period_change_history_absence_period FOREIGN KEY (absence_period_id) REFERENCES absence_period (absence_period_id);
ALTER TABLE period_change_history ADD CONSTRAINT fk_period_change_history_grade_period FOREIGN KEY (grade_period_id) REFERENCES grade_period (grade_period_id);
ALTER TABLE period_change_history ADD CONSTRAINT fk_period_change_history_appointment FOREIGN KEY (appointment_id) REFERENCES appointment (appointment_id);
ALTER TABLE period_change_history ADD CONSTRAINT fk_period_change_history_created_by FOREIGN KEY (created_by) REFERENCES account (account_id);

GRANT INSERT ON groupware.period_change_history TO 'GW_APP'@'%';
