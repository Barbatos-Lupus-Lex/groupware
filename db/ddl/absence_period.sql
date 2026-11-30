
CREATE TABLE absence_period (
	absence_period_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
	employee_id BIGINT NOT NULL,
	absence_type VARCHAR(30) NOT NULL,
	start_date DATE NOT NULL,                 
	end_date DATE NULL,                      
	appointment_id BIGINT NOT NULL,           
	end_appointment_id BIGINT NULL,           
	created_at DATETIME(6) NOT NULL,
	created_by BIGINT NOT NULL,
	updated_at DATETIME(6) NOT NULL,
	updated_by BIGINT NOT NULL,
	version INT NOT NULL,
	-- UNIQUE
	UNIQUE KEY ux_absence_period_end_date_null ((CASE WHEN end_date IS NULL THEN employee_id END)),
	-- 기준일 조회·겹침 검사·발령 취소
	INDEX ix_absence_period_employee (employee_id, start_date),
	-- CHECK (문자열 컬럼은 CHECK IN이 걸린 absence_type 하나라 not_empty는 두지 않음, M3)
	CONSTRAINT ck_absence_period_type CHECK (absence_type IN ('PARENTAL', 'FAMILY_CARE', 'ILLNESS', 'PERSONAL')),
	CONSTRAINT ck_absence_period_date_range CHECK (end_date >= start_date),
	CONSTRAINT ck_absence_period_end_appointment CHECK (end_appointment_id IS NULL OR end_date IS NOT NULL)
) ENGINE = InnoDB;

ALTER TABLE absence_period
ADD CONSTRAINT fk_absence_period_employee FOREIGN KEY (employee_id) REFERENCES employee (employee_id),
ADD CONSTRAINT fk_absence_period_appointment FOREIGN KEY (appointment_id) REFERENCES appointment (appointment_id),
ADD CONSTRAINT fk_absence_period_end_appointment FOREIGN KEY (end_appointment_id) REFERENCES appointment (appointment_id),
ADD CONSTRAINT fk_absence_period_created_by FOREIGN KEY (created_by) REFERENCES account (account_id),
ADD CONSTRAINT fk_absence_period_updated_by FOREIGN KEY (updated_by) REFERENCES account (account_id);
GRANT INSERT, UPDATE (end_date, end_appointment_id, updated_at, updated_by, version) ON groupware.absence_period TO 'GW_APP'@'%';


-- GW_OWNER 창
-- [확인용] SHOW INDEX FROM absence_period;
-- 기대 8줄(인덱스 7개): PRIMARY 1, ux_absence_period_end_date_null 1(Column_name NULL, Expression에 식),
-- ix_absence_period_employee 2, FK 자동 인덱스 4(appointment·end_appointment·created_by·updated_by)
-- employee FK는 ix가 받치므로 자동 인덱스가 생기지 않음
-- [확인용] SELECT CONSTRAINT_NAME, COLUMN_NAME, REFERENCED_TABLE_NAME
-- [확인용] FROM information_schema.KEY_COLUMN_USAGE
-- [확인용] WHERE TABLE_SCHEMA = 'groupware' AND TABLE_NAME = 'absence_period' AND REFERENCED_TABLE_NAME IS NOT NULL;
-- 기대 5행

-- GW_APP 창
-- [확인용] SHOW GRANTS;
-- 기대: absence_period 줄에 INSERT와 UPDATE 컬럼 다섯(end_date, end_appointment_id, updated_at, updated_by, version). 컬럼 순서는 다르게 보일 수 있음


