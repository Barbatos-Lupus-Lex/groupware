package com.groupware.form;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.organization.DepartmentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApprovalRulesTest {

    @Test
    @DisplayName("상신하는 날짜에 적용 기간이 걸쳐 있는 전결 규칙이 NONE 하나뿐이면 그 규칙으로 상신한다.")
    void picksTheOnlyNoneRule() {
        ApprovalRules approvalRules = new ApprovalRules(List.of(noneRule(1L)));

        ApprovalRule rule = approvalRules.ruleForSubmission();

        assertThat(rule.approvalRuleId()).isEqualTo(1L);
        assertThat(rule.finalApprovalDepartmentType()).isEqualTo(DepartmentType.TEAM);
    }

    @Test
    @DisplayName("상신하는 날짜에 적용 기간이 걸쳐 있는 전결 규칙이 하나도 없으면 상신 요청을 APPROVAL_RULE_UNAVAILABLE로 거절한다.")
    void rejectsWhenNoRule() {
        ApprovalRules approvalRules = new ApprovalRules(List.of());

        assertThatThrownBy(() -> approvalRules.ruleForSubmission())
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.APPROVAL_RULE_UNAVAILABLE);
    }

    @Test
    @DisplayName("상신하는 날짜에 적용 기간이 걸쳐 있는 전결 규칙이 두 개면, 둘 다 NONE이어도 어느 것을 쓸지 정할 수 없어 상신 요청을 APPROVAL_RULE_UNAVAILABLE로 거절한다.")
    void rejectsWhenTwoRules() {
        ApprovalRules approvalRules = new ApprovalRules(List.of(noneRule(1L), noneRule(2L)));

        assertThatThrownBy(() -> approvalRules.ruleForSubmission())
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.APPROVAL_RULE_UNAVAILABLE);
    }

    @Test
    @DisplayName("상신하는 날짜에 적용 기간이 걸쳐 있는 전결 규칙이 NONE이 아니면 이번 조각에서는 상신 요청을 APPROVAL_RULE_UNAVAILABLE로 거절한다.")
    void rejectsWhenRuleIsNotNone() {
        ApprovalRule daysRule = new ApprovalRule(3L, RuleConditionType.DAYS,
                new BigDecimal("0"), new BigDecimal("3"), DepartmentType.TEAM);
        ApprovalRules approvalRules = new ApprovalRules(List.of(daysRule));

        assertThatThrownBy(() -> approvalRules.ruleForSubmission())
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.APPROVAL_RULE_UNAVAILABLE);
    }

    private static ApprovalRule noneRule(long approvalRuleId) {
        return new ApprovalRule(approvalRuleId, RuleConditionType.NONE, null, null, DepartmentType.TEAM);
    }
}
