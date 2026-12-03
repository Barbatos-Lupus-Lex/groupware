-- 회사 개설 스크립트 (미결 대장 L45, 인계 1-3)
-- 실행 계정: GW_OWNER. 한 트랜잭션. COMMIT은 맨 끝 검사 SELECT를 본 뒤 손으로 실행한다.
-- 실행 전에 0단계(빈 테이블 확인)를 따로 실행해 모두 0인지 본다.
-- 이 파일에는 비밀번호 해시를 저장하지 않는다. 해시는 DBeaver 편집기의 사본에만 붙여넣는다.

-- =====================================================================
-- 0단계: 빈 테이블 확인 (이 블록만 먼저 실행, 모든 값이 0이어야 함)
-- =====================================================================
SELECT 'department' AS table_name, COUNT(*) AS row_count FROM department
UNION ALL SELECT 'department_history', COUNT(*) FROM department_history
UNION ALL SELECT 'organization_chart_version', COUNT(*) FROM organization_chart_version
UNION ALL SELECT 'employee', COUNT(*) FROM employee
UNION ALL SELECT 'account', COUNT(*) FROM account
UNION ALL SELECT 'role', COUNT(*) FROM role
UNION ALL SELECT 'role_permission', COUNT(*) FROM role_permission
UNION ALL SELECT 'role_grant', COUNT(*) FROM role_grant
UNION ALL SELECT 'appointment', COUNT(*) FROM appointment
UNION ALL SELECT 'department_membership', COUNT(*) FROM department_membership
UNION ALL SELECT 'grade', COUNT(*) FROM grade
UNION ALL SELECT 'grade_period', COUNT(*) FROM grade_period
UNION ALL SELECT 'audit_log', COUNT(*) FROM audit_log;

-- 1단계: 값 (환경마다 이 블록만 바꾼다)
SET @company_code       = 'HQ';
SET @company_name       = '개발 테스트 회사';
SET @admin_employee_no  = 'E0001';
SET @admin_name         = '홍길동';
SET @admin_birth_date   = '1990-01-01';
SET @admin_login_id     = 'admin';
SET @admin_grade_name   = '대표';
SET @admin_role_name    = '관리자';
SET @admin_password_hash = '<PasswordHashTool 출력을 여기에 붙여넣기>';
SET @now          = CONVERT_TZ(UTC_TIMESTAMP(6), '+00:00', '+09:00');
SET @opening_date = DATE(@now);
SET @system_account_id = 1;
SET @admin_password_hash = TRIM(@admin_password_hash);
SET @admin_password_hash = IF(@admin_password_hash LIKE '{argon2}$argon2id$%', @admin_password_hash, NULL);

-- 2단계: 넣기 (L45 순서)
START TRANSACTION;

INSERT INTO account (account_id, account_type, employee_id, login_id, password_hash, recovery_code_hash,
                     temporary_password_expires_at, failed_login_count, unlock_at, locked_at,
                     login_eligibility_changed_at, created_at, created_by, updated_at, updated_by, version)
VALUES (@system_account_id, 'SYSTEM', NULL, 'system', NULL, NULL,
        NULL, 0, NULL, NULL,
        NULL, @now, @system_account_id, @now, @system_account_id, 0);



INSERT INTO department (department_code, department_name, parent_department_id, department_type, display_order,
                        established_date, abolished_date, created_at, created_by, updated_at, updated_by)
VALUES (@company_code, @company_name, NULL, 'COMPANY', 1,
        @opening_date, NULL, @now, @system_account_id, @now, @system_account_id);
SET @company_department_id = LAST_INSERT_ID();

INSERT INTO department_history (department_id, start_date, end_date, department_name, parent_department_id,
                                department_type, reorganization_id, created_at, created_by)
VALUES (@company_department_id, @opening_date, NULL, @company_name, NULL,
        'COMPANY', NULL, @now, @system_account_id);



INSERT INTO organization_chart_version (organization_chart_version_id, current_version, updated_at, updated_by)
VALUES (1, 0, @now, @system_account_id);



INSERT INTO role (role_name, created_at, created_by, updated_at, updated_by, version)
VALUES (@admin_role_name, @now, @system_account_id, @now, @system_account_id, 0);
SET @admin_role_id = LAST_INSERT_ID();



INSERT INTO role_permission (role_id, permission_type, created_at, created_by)
VALUES (@admin_role_id, 'APPOINTMENT_WRITE',    @now, @system_account_id),
       (@admin_role_id, 'REORGANIZATION_APPLY', @now, @system_account_id),
       (@admin_role_id, 'EMPLOYEE_MANAGE',      @now, @system_account_id),
       (@admin_role_id, 'ACCOUNT_MANAGE',       @now, @system_account_id),
       (@admin_role_id, 'ROLE_MANAGE',          @now, @system_account_id),
       (@admin_role_id, 'AUDIT_LOG_READ',       @now, @system_account_id),
       (@admin_role_id, 'DOCUMENT_ADMIN',       @now, @system_account_id),
       (@admin_role_id, 'TERMINATED_DATA_READ', @now, @system_account_id);



INSERT INTO employee (employee_no, employee_name, hire_date, termination_date, birth_date, birthday_visible,
                      personal_data_archived_at, previous_employee_id,
                      created_at, created_by, updated_at, updated_by, version)
VALUES (@admin_employee_no, @admin_name, @opening_date, NULL, @admin_birth_date, 'N',
        NULL, NULL,
        @now, @system_account_id, @now, @system_account_id, 0);
SET @admin_employee_id = LAST_INSERT_ID();

INSERT INTO account (account_type, employee_id, login_id, password_hash, recovery_code_hash,
                     temporary_password_expires_at, failed_login_count, unlock_at, locked_at,
                     login_eligibility_changed_at, created_at, created_by, updated_at, updated_by, version)
VALUES ('REGULAR', @admin_employee_id, @admin_login_id, @admin_password_hash, NULL,
        NULL, 0, NULL, NULL,
        NULL, @now, @system_account_id, @now, @system_account_id, 0);
SET @admin_account_id = LAST_INSERT_ID();



INSERT INTO appointment (employee_id, appointment_type, effective_date, reason, basis_document_no, self_related,
                         canceled_at, canceled_by, cancel_reason,
                         created_at, created_by, updated_at, updated_by, version)
VALUES (@admin_employee_id, 'COMPANY_OPENING', @opening_date, '회사 개설', NULL, 'N',
        NULL, NULL, NULL,
        @now, @system_account_id, @now, @system_account_id, 0);
SET @opening_appointment_id = LAST_INSERT_ID();



INSERT INTO department_membership (employee_id, department_id, start_date, end_date, appointment_id, end_appointment_id,
                                   created_at, created_by, updated_at, updated_by, version)
VALUES (@admin_employee_id, @company_department_id, @opening_date, NULL, @opening_appointment_id, NULL,
        @now, @system_account_id, @now, @system_account_id, 0);



INSERT INTO grade (grade_name, display_order, active, created_at, created_by, updated_at, updated_by, version)
VALUES (@admin_grade_name, 1, 'Y', @now, @system_account_id, @now, @system_account_id, 0);
SET @admin_grade_id = LAST_INSERT_ID();



INSERT INTO grade_period (employee_id, grade_id, start_date, end_date, appointment_id, end_appointment_id,
                          created_at, created_by, updated_at, updated_by, version)
VALUES (@admin_employee_id, @admin_grade_id, @opening_date, NULL, @opening_appointment_id, NULL,
        @now, @system_account_id, @now, @system_account_id, 0);




INSERT INTO role_grant (account_id, role_id, grant_type, start_at, reason,
                        revoked_at, revoked_by, revoke_reason,
                        created_at, created_by, updated_at, updated_by, version)
VALUES (@admin_account_id, @admin_role_id, 'NORMAL', @now, '회사 개설: 첫 관리자',
        NULL, NULL, NULL,
        @now, @system_account_id, @now, @system_account_id, 0);
SET @admin_role_grant_id = LAST_INSERT_ID();




INSERT INTO audit_log (audit_action_type, target_account_id, target_employee_id, target_table_type, target_row_id,
                       detail, reason, self_related, role_activation_id, session_login_history_id, ip_address,
                       actual_user_employee_id, created_at, created_by)
VALUES ('ROLE_CREATED',        NULL,              NULL,               'ROLE',        @admin_role_id,
        NULL, '회사 개설: 관리자 역할과 기능 권한 8개', 'N', NULL, NULL, NULL, NULL, @now, @system_account_id),
       ('ACCOUNT_CREATED',     @admin_account_id, NULL,               NULL,          NULL,
        NULL, '회사 개설: 첫 관리자 계정',             'N', NULL, NULL, NULL, NULL, @now, @system_account_id),
       ('APPOINTMENT_CREATED', NULL,              @admin_employee_id, 'APPOINTMENT', @opening_appointment_id,
        NULL, '회사 개설 발령',                        'N', NULL, NULL, NULL, NULL, @now, @system_account_id),
       ('ROLE_GRANTED',        @admin_account_id, NULL,               'ROLE_GRANT',  @admin_role_grant_id,
        NULL, '회사 개설: 첫 관리자에게 관리자 역할',   'N', NULL, NULL, NULL, NULL, @now, @system_account_id);


-- 3단계: 검사 SELECT (기대값과 모두 같으면 COMMIT, 하나라도 다르면 ROLLBACK 시킨다)
SELECT 'department'                AS item, COUNT(*) AS actual, 1 AS expected FROM department
UNION ALL SELECT 'department_history',          COUNT(*), 1 FROM department_history
UNION ALL SELECT 'organization_chart_version',  COUNT(*), 1 FROM organization_chart_version
UNION ALL SELECT 'employee',                    COUNT(*), 1 FROM employee
UNION ALL SELECT 'account',                     COUNT(*), 2 FROM account
UNION ALL SELECT 'role',                        COUNT(*), 1 FROM role
UNION ALL SELECT 'role_permission',             COUNT(*), 8 FROM role_permission
UNION ALL SELECT 'role_grant',                  COUNT(*), 1 FROM role_grant
UNION ALL SELECT 'appointment',                 COUNT(*), 1 FROM appointment
UNION ALL SELECT 'department_membership',       COUNT(*), 1 FROM department_membership
UNION ALL SELECT 'grade',                       COUNT(*), 1 FROM grade
UNION ALL SELECT 'grade_period',                COUNT(*), 1 FROM grade_period
UNION ALL SELECT 'audit_log',                   COUNT(*), 4 FROM audit_log
UNION ALL SELECT 'department_without_history',  COUNT(*), 0 FROM department d
WHERE NOT EXISTS (SELECT 1 FROM department_history h WHERE h.department_id = d.department_id)
UNION ALL SELECT 'admin_hash_format',           COUNT(*), 1 FROM account
WHERE account_type = 'REGULAR' AND password_hash LIKE '{argon2}$argon2id$v=19$m=19456,t=2,p=1$%'
  AND CHAR_LENGTH(password_hash) = 105;

-- COMMIT;
-- ROLLBACK;
