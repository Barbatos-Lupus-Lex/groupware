package com.groupware.organization;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * OrganizationQueryServiceTest에서 쓸 데이터를 개발 DB에 넣는다.
 */
public class OrganizationFixture {

    private static final String REASON = "조직 조회 테스트";
    // 재직자는 생년월일이 꼭 있어야 한다(ck_employee_birth_date_archived). 실제 개인정보가 아닌 고정된 가짜 값이다.
    private static final LocalDate BIRTH_DATE = LocalDate.of(1990, 1, 1);

    private final JdbcTemplate jdbcTemplate;
    private final long accountId;
    private final LocalDateTime now;
    private final LocalDate startDate;
    private final long companyId;
    private final long reorganizationId;
    private final String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    private int sequence;

    private OrganizationFixture(JdbcTemplate jdbcTemplate, long accountId, LocalDateTime now,
                                LocalDate startDate, long companyId, long reorganizationId) {
        this.jdbcTemplate = jdbcTemplate;
        this.accountId = accountId;
        this.now = now;
        this.startDate = startDate;
        this.companyId = companyId;
        this.reorganizationId = reorganizationId;
    }

    /**
     * 기존 회사 루트를 찾고, 새 부서 이력이 가리킬 개편 행을 하나 넣은 뒤 Fixture를 돌려준다.
     * startDate는 부서·직급 이름·소속·직급 기간이 시작하는 날이고, baseDate는 테스트의 기준일이다.
     */
    public static OrganizationFixture prepare(JdbcTemplate jdbcTemplate, long accountId, Clock clock,
                                              LocalDate startDate, LocalDate baseDate) {
        LocalDateTime now = LocalDateTime.now(clock);
        long companyId = findCompany(jdbcTemplate, baseDate);
        long reorganizationId = insertReorganization(jdbcTemplate, accountId, now, startDate);
        return new OrganizationFixture(jdbcTemplate, accountId, now, startDate, companyId, reorganizationId);
    }

    public long companyId() {
        return companyId;
    }

    public FixtureGrade grade() {
        String name = "테스트직급 " + suffix;
        long gradeId = insert(jdbcTemplate, """
                INSERT INTO grade (grade_name, display_order, active,
                                   created_at, created_by, updated_at, updated_by, version)
                VALUES (?, ?, 'Y', ?, ?, ?, ?, 0)
                """, name, 999, now, accountId, now, accountId);
        insert(jdbcTemplate, """
                INSERT INTO grade_name_history (grade_id, grade_name, start_date, created_at, created_by)
                VALUES (?, ?, ?, ?, ?)
                """, gradeId, name, startDate, now, accountId);
        return new FixtureGrade(gradeId, name);
    }

    /**
     * 부서 행과 부서 이력 행을 함께 넣는다.
     * 상위 부서가 있는 부서 이력은 개편 ID가 꼭 있어야 하므로(ck_department_history_reorganization) 준비 때 만든 개편을 쓴다.
     */
    public FixtureDepartment department(String label, DepartmentType type, long parentDepartmentId) {
        int number = ++sequence;
        String name = label + " " + suffix;
        String code = "D" + number + "-" + suffix;
        long departmentId = insert(jdbcTemplate, """
                INSERT INTO department (department_code, department_name, parent_department_id, department_type,
                                        display_order, established_date,
                                        created_at, created_by, updated_at, updated_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, code, name, parentDepartmentId, type.name(), number, startDate, now, accountId, now, accountId);
        insert(jdbcTemplate, """
                INSERT INTO department_history (department_id, start_date, department_name, parent_department_id,
                                                department_type, reorganization_id, created_at, created_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, departmentId, startDate, name, parentDepartmentId, type.name(), reorganizationId, now, accountId);
        return new FixtureDepartment(departmentId, name);
    }

    public long employee(String name, long departmentId, long gradeId) {
        return employee(name, departmentId, gradeId, null);
    }

    /**
     * 사원 행, 입사 발령, 소속 기간, 직급 기간을 함께 넣는다. 퇴사일이 없으면 null을 넘긴다.
     * 생년월일은 넣고 개인정보 분리 보관 시각은 비워 둔다. 아직 밤 작업이 옮기기 전인 사원이기 때문이다.
     */
    long employee(String name, long departmentId, long gradeId, LocalDate terminationDate) {
        String employeeNo = "E" + (++sequence) + "-" + suffix;
        long employeeId = insert(jdbcTemplate, """
                INSERT INTO employee (employee_no, employee_name, hire_date, termination_date,
                                      birth_date, birthday_visible,
                                      created_at, created_by, updated_at, updated_by, version)
                VALUES (?, ?, ?, ?, ?, 'N', ?, ?, ?, ?, 0)
                """, employeeNo, name, startDate, terminationDate,
                BIRTH_DATE, now, accountId, now, accountId);
        long hireAppointmentId = appointment(employeeId, "HIRE", startDate);
        insert(jdbcTemplate, """
                INSERT INTO department_membership (employee_id, department_id, start_date, appointment_id,
                                                   created_at, created_by, updated_at, updated_by, version)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0)
                """, employeeId, departmentId, startDate, hireAppointmentId, now, accountId, now, accountId);
        insert(jdbcTemplate, """
                INSERT INTO grade_period (employee_id, grade_id, start_date, appointment_id,
                                          created_at, created_by, updated_at, updated_by, version)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0)
                """, employeeId, gradeId, startDate, hireAppointmentId, now, accountId, now, accountId);
        return employeeId;
    }

    /**
     * 보직 발령과 보직 기간을 넣는다. dutyEndDate는 그날을 포함하지 않으며, 끝이 없으면 null을 넘긴다.
     */
    public void duty(long employeeId, long departmentId, DutyType dutyType, LocalDate dutyStartDate, LocalDate dutyEndDate) {
        long appointmentId = appointment(employeeId, "REASSIGNMENT", dutyStartDate);
        insert(jdbcTemplate, """
                INSERT INTO duty_assignment (department_id, employee_id, duty_type, start_date, end_date, appointment_id,
                                             created_at, created_by, updated_at, updated_by, version)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
                """, departmentId, employeeId, dutyType.name(), dutyStartDate, dutyEndDate, appointmentId,
                now, accountId, now, accountId);
    }

    /**
     * 휴직 발령과 휴직 기간을 넣는다. returnDate(복직일)는 휴직에 포함하지 않는다.
     */
    void absence(long employeeId, LocalDate absenceStartDate, LocalDate returnDate) {
        long appointmentId = appointment(employeeId, "ABSENCE", absenceStartDate);
        insert(jdbcTemplate, """
                INSERT INTO absence_period (employee_id, absence_type, start_date, end_date, appointment_id,
                                            created_at, created_by, updated_at, updated_by, version)
                VALUES (?, 'PERSONAL', ?, ?, ?, ?, ?, ?, ?, 0)
                """, employeeId, absenceStartDate, returnDate, appointmentId, now, accountId, now, accountId);
    }

    /**
     * 직무대리 지정을 넣는다. 조회 SQL은 created_at을 지정 시각으로 보므로 assignedAt을 created_at에 넣는다.
     * 취소하지 않은 지정이면 canceledAt에 null을 넘긴다.
     */
    void acting(long departmentId, long employeeId, int priority, LocalDateTime assignedAt, LocalDateTime canceledAt) {
        Long canceledBy = canceledAt == null ? null : accountId;
        LocalDateTime updatedAt = canceledAt == null ? assignedAt : canceledAt;
        insert(jdbcTemplate, """
                INSERT INTO acting_assignment (department_id, acting_employee_id, priority, canceled_at, canceled_by,
                                               created_at, created_by, updated_at, updated_by, version)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
                """, departmentId, employeeId, priority, canceledAt, canceledBy,
                assignedAt, accountId, updatedAt, accountId);
    }

    public void proxy(long originalApproverEmployeeId, long proxyEmployeeId, LocalDateTime startAt, LocalDateTime endAt,
               LocalDateTime canceledAt) {
        Long canceledBy = canceledAt == null ? null : accountId;
        insert(jdbcTemplate, """
                INSERT INTO proxy_assignment (original_approver_employee_id, proxy_employee_id, start_at, end_at,
                                              canceled_at, canceled_by, created_at, created_by, updated_at, updated_by,
                                              version)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
                """, originalApproverEmployeeId, proxyEmployeeId, startAt, endAt, canceledAt, canceledBy,
                now, accountId, now, accountId);
    }

    private long appointment(long employeeId, String appointmentType, LocalDate effectiveDate) {
        return insert(jdbcTemplate, """
                INSERT INTO appointment (employee_id, appointment_type, effective_date, reason, self_related,
                                         created_at, created_by, updated_at, updated_by, version)
                VALUES (?, ?, ?, ?, 'N', ?, ?, ?, ?, 0)
                """, employeeId, appointmentType, effectiveDate, REASON, now, accountId, now, accountId);
    }

    /**
     * 루트 부서는 DB 전체에 하나뿐이므로(ux_department_root) 새로 만들지 않고 기존 회사를 쓴다.
     */
    private static long findCompany(JdbcTemplate jdbcTemplate, LocalDate baseDate) {
        List<Long> roots = jdbcTemplate.queryForList(
                "SELECT department_id FROM department WHERE parent_department_id IS NULL", Long.class);
        if (roots.isEmpty()) {
            throw new IllegalStateException("회사 루트 부서가 없습니다. 회사 개설 데이터를 먼저 넣으세요");
        }
        long companyId = roots.getFirst();
        Integer validHistories = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                  FROM department_history AS dh
                 WHERE dh.department_id = ?
                   AND dh.start_date <= ?
                   AND (dh.end_date IS NULL OR dh.end_date > ?)
                """, Integer.class, companyId, baseDate, baseDate);
        if (validHistories == null || validHistories == 0) {
            throw new IllegalStateException("기준일에 유효한 회사 부서 이력이 없습니다. 회사 개설 데이터를 확인하세요");
        }
        return companyId;
    }

    /**
     * 적용 조직도 버전은 겹치면 안 되므로 기존 최댓값 + 1을 쓴다.
     * applied_at은 비워 둔다. 채우면 '적용일 ≥ 효력일' 검사(ck_reorganization_applied_date)에 걸린다.
     */
    private static long insertReorganization(JdbcTemplate jdbcTemplate, long accountId,
                                             LocalDateTime now, LocalDate effectiveDate) {
        Long nextVersion = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(applied_organization_chart_version), 0) + 1 FROM reorganization", Long.class);
        return insert(jdbcTemplate, """
                INSERT INTO reorganization (effective_date, reason, applied_organization_chart_version,
                                            created_at, created_by)
                VALUES (?, ?, ?, ?, ?)
                """, effectiveDate, REASON, nextVersion, now, accountId);
    }

    /**
     * INSERT를 실행하고 AUTO_INCREMENT로 만들어진 키를 돌려준다.
     */
    private static long insert(JdbcTemplate jdbcTemplate, String sql, Object... args) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int index = 0; index < args.length; index++) {
                statement.setObject(index + 1, args[index]);
            }
            return statement;
        }, keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    public record FixtureDepartment(long id, String name) {
    }

    public record FixtureGrade(long id, String name) {
    }
}
