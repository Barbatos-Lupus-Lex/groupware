package com.groupware.form;

import com.groupware.organization.DepartmentType;

import java.math.BigDecimal;
import java.util.Objects;

public record ApprovalRule(
        long approvalRuleId,
        RuleConditionType ruleConditionType,
        BigDecimal conditionMinValue,
        BigDecimal conditionMaxValue,
        DepartmentType finalApprovalDepartmentType
) {
    public ApprovalRule {
        Objects.requireNonNull(ruleConditionType, "ruleConditionType");
        Objects.requireNonNull(finalApprovalDepartmentType, "finalApprovalDepartmentType");
    }
}
