package com.groupware.form;

import com.groupware.account.WithRegularAccount;
import com.groupware.common.CurrentAccountProvider;
import com.groupware.organization.DepartmentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@WithRegularAccount
class FormQueryServiceTest {

    private static final LocalDate START_DATE = LocalDate.of(2030, 1, 1);
    private static final LocalDate BASE_DATE = LocalDate.of(2030, 1, 15);
    private static final LocalDate NEXT_RULE_DATE = LocalDate.of(2030, 2, 1);

    @Autowired
    private FormQueryService formQueryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CurrentAccountProvider currentAccountProvider;

    @Autowired
    private Clock clock;

    private FormFixture fixture;

    @BeforeEach
    void setUp() {
        fixture = FormFixture.prepare(jdbcTemplate, currentAccountProvider.currentAccountId(), clock);
    }

    @Test
    @DisplayName("기준일에 유효한 조건 없는 전결 규칙을 돌려준다.")
    void findsRuleValidOnBaseDate() {
        long formId = fixture.activeForm();
        long ruleId = fixture.approvalRule(formId, RuleConditionType.NONE, null, null,
                DepartmentType.TEAM, START_DATE, null);

        List<ApprovalRule> rules = formQueryService.findApprovalRules(formId, BASE_DATE);

        assertThat(rules).containsExactly(
                new ApprovalRule(ruleId, RuleConditionType.NONE, null, null, DepartmentType.TEAM));
    }

    @Test
    @DisplayName("기준일에 끝난 규칙과 아직 시작하지 않은 규칙은 돌려주지 않는다.")
    void excludesRulesOutsideBaseDate() {
        long formId = fixture.activeForm();
        // 기준일에 끝남(끝 미포함) → 빠짐
        fixture.approvalRule(formId, RuleConditionType.NONE, null, null,
                DepartmentType.TEAM, START_DATE, BASE_DATE);
        // 기준일에 시작(시작 포함) → 나옴
        long currentRuleId = fixture.approvalRule(formId, RuleConditionType.NONE, null, null,
                DepartmentType.OFFICE, BASE_DATE, NEXT_RULE_DATE);
        // 기준일 뒤에 시작 → 빠짐
        fixture.approvalRule(formId, RuleConditionType.NONE, null, null,
                DepartmentType.DIVISION, NEXT_RULE_DATE, null);

        List<ApprovalRule> rules = formQueryService.findApprovalRules(formId, BASE_DATE);

        assertThat(rules).extracting(rule -> rule.approvalRuleId()).containsExactly(currentRuleId);
    }

    @Test
    @DisplayName("같은 날 유효한 일수 규칙이 둘이면 둘 다 돌려준다.")
    void findsAllRulesValidOnSameDay() {
        long formId = fixture.activeForm();
        long underThreeDaysId = fixture.approvalRule(formId, RuleConditionType.DAYS,
                new BigDecimal("0"), new BigDecimal("3"), DepartmentType.TEAM, START_DATE, null);
        long threeDaysOrMoreId = fixture.approvalRule(formId, RuleConditionType.DAYS,
                new BigDecimal("3"), null, DepartmentType.OFFICE, START_DATE, null);

        List<ApprovalRule> rules = formQueryService.findApprovalRules(formId, BASE_DATE);

        // DECIMAL(15,2)는 3을 3.00으로 돌려주고 BigDecimal.equals는 자릿수까지 비교하므로, 범위 값 대신 ID와 부서 유형으로 확인한다.
        assertThat(rules)
                .extracting(rule -> rule.approvalRuleId(), rule -> rule.finalApprovalDepartmentType())
                .containsExactlyInAnyOrder(
                        tuple(underThreeDaysId, DepartmentType.TEAM),
                        tuple(threeDaysOrMoreId, DepartmentType.OFFICE));
    }

    @Test
    @DisplayName("옛 양식 버전 ID로 찾아도 그 양식의 지금 버전을 돌려준다.")
    void findsCurrentVersionFromOldVersionId() {
        long formId = fixture.activeForm();
        long oldVersionId = fixture.formVersion(formId, 1);
        long currentVersionId = fixture.formVersion(formId, 2);

        assertThat(formQueryService.findCurrentByFormVersionId(oldVersionId))
                .contains(new CurrentFormVersion(formId, currentVersionId, "ALL"));
    }

    @Test
    @DisplayName("사용 안 함 양식의 버전 ID로 찾으면 빈 값을 돌려준다.")
    void returnsEmptyForInactiveForm() {
        long formId = fixture.inactiveForm();
        long formVersionId = fixture.formVersion(formId, 1);

        assertThat(formQueryService.findCurrentByFormVersionId(formVersionId)).isEmpty();
    }
}
