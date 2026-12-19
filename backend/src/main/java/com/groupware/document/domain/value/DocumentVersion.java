package com.groupware.document.domain.value;

import java.math.BigDecimal;
import java.util.Objects;

public record DocumentVersion(
        int submissionRound,
        long formVersionId,
        String body,
        String rendererVersion,
        long approvalRuleId,
        BigDecimal ruleConditionValue,
        DrafterSignature drafterSignature
) {
    public static final String CURRENT_RENDERER_VERSION = "R1";

    public DocumentVersion {
        if (submissionRound < 1) {
            throw new IllegalArgumentException("상신 회차는 1부터입니다.");
        }
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(rendererVersion, "rendererVersion");

        if (ruleConditionValue != null && ruleConditionValue.signum() < 0) {
            throw new IllegalArgumentException("규칙 판단에 쓴 값은 0 이상이어야 합니다.");
        }
        Objects.requireNonNull(drafterSignature, "drafterSignature");
    }
}
