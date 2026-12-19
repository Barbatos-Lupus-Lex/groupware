package com.groupware.form;

import com.groupware.organization.DepartmentType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * FormQueryServiceTest에서 쓸 양식 / 양식 버전 / 전결 규칙을 개발 DB에 넣는다.
 */
public class FormFixture {

    private static final String TEMPLATE = "{}";

    private final JdbcTemplate jdbcTemplate;
    private final long accountId;
    private final LocalDateTime now;
    private final String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    private int sequence;

    private FormFixture(JdbcTemplate jdbcTemplate, long accountId, LocalDateTime now) {
        this.jdbcTemplate = jdbcTemplate;
        this.accountId = accountId;
        this.now = now;
    }

    public static FormFixture prepare(JdbcTemplate jdbcTemplate, long accountId, Clock clock) {
        return new FormFixture(jdbcTemplate, accountId, LocalDateTime.now(clock));
    }

    public long activeForm() {
        return form("Y");
    }

    public long inactiveForm() {
        return form("N");
    }

    /**
     * 양식 버전을 넣는다. 번호는 한 양식 안에서 겹치면 안 된다(x_form_version_number).u
     */
    public long formVersion(long formId, int formVersionNumber) {
        return formVersion(formId, formVersionNumber, "테스트양식 " + suffix, TEMPLATE);
    }

    public long formVersion(long formId, int formVersionNumber, String formName, String template) {
        return insert(jdbcTemplate, """
                INSERT INTO form_version (form_id, form_version_number, form_name, template,
                                          disclosure_scope_type, created_at, created_by)
                VALUES (?, ?, ?, ?, 'ALL', ?, ?)
                """, formId, formVersionNumber, formName, template, now, accountId);
    }

    /**
     * 전결 규칙을 넣는다. NONE이면 범위 두 칸에 null을 넘긴다(ck_approval_rule_condition).
     * endDate는 그날을 포함하지 않으며, 끝이 없으면 null을 넘긴다.
     */
    public long approvalRule(long formId, RuleConditionType ruleConditionType,
                             BigDecimal conditionMinValue, BigDecimal conditionMaxValue,
                             DepartmentType finalApprovalDepartmentType, LocalDate startDate, LocalDate endDate) {
        return insert(jdbcTemplate, """
                INSERT INTO approval_rule (form_id, rule_condition_type, condition_min_value, condition_max_value,
                                           final_approval_department_type, start_date, end_date,
                                           created_at, created_by, updated_at, updated_by, version)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
                """, formId, ruleConditionType.name(), conditionMinValue, conditionMaxValue,
                finalApprovalDepartmentType.name(), startDate, endDate, now, accountId, now, accountId);
    }

    private long form(String active) {
        String code = "F" + (++sequence) + "-" + suffix;
        return insert(jdbcTemplate, """
                INSERT INTO form (form_code, active, created_at, created_by, updated_at, updated_by, version)
                VALUES (?, ?, ?, ?, ?, ?, 0)
                """, code, active, now, accountId, now, accountId);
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
}
