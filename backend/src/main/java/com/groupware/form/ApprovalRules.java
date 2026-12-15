package com.groupware.form;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;

import java.util.List;
import java.util.Objects;

public final class ApprovalRules {

    private final List<ApprovalRule> rules;

    // 전결 규칙은 관리자가 양식마다 미리 등록해 두는 설정이다.
    // 여기에는 상신하는 날짜에 적용 기간이 걸쳐 있는 규칙만 들어온다(기간으로 거르는 일은 FormQueryService가 한다).
    // 적용 기간은 시작일부터 종료일 전날까지이고, 종료일이 비어 있으면 계속 적용된다.
    public ApprovalRules(List<ApprovalRule> rules) {
        // 바깥 목록이 나중에 바뀌어도 영향을 받지 않게 복사해 둔다
        this.rules = List.copyOf(Objects.requireNonNull(rules, "rules"));
    }

    // 상신에 쓸 규칙을 고른다. 이번은 NONE만 쓴다
    public ApprovalRule ruleForSubmission() {
        // 상신하는 날짜에 적용 기간이 걸쳐 있는 규칙이 하나도 없거나 두 개 이상이면,
        // 어느 규칙으로 결재선을 만들지 정할 수 없다
        if (rules.size() != 1) {
            throw new BusinessException(ErrorCode.APPROVAL_RULE_UNAVAILABLE);
        }

        // 위에서 규칙이 정확히 하나임을 확인했으므로, 처음 것이 곧 하나뿐인 규칙이다
        ApprovalRule rule = rules.getFirst();
        // DAYS·AMOUNT는 일수나 금액 입력이 필요해 다음에 다룬다
        if (rule.ruleConditionType() != RuleConditionType.NONE) {
            throw new BusinessException(ErrorCode.APPROVAL_RULE_UNAVAILABLE);
        }

        return rule;
    }
}
