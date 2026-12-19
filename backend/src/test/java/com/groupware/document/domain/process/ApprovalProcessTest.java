package com.groupware.document.domain.process;

import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.value.ApproverSignature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ApprovalProcessTest {

    private static final LocalDateTime PROCESSED_AT = LocalDateTime.of(2026, 12, 16, 14, 0);
    private static final ApproverSignature SIGNATURE = new ApproverSignature("이실장", "경영지원실", "이사", "실장");

    @Test
    @DisplayName("의견을 적지 않았으면 null로 받는다.")
    void opinionCanBeAbsent() {
        ApprovalProcess process = new ApprovalProcess(12L, ApprovalProcessType.SELF, PROCESSED_AT, null, SIGNATURE);

        assertThat(process.opinion()).isNull();
    }

    @Test
    @DisplayName("공백뿐인 의견은 DB의 빈 문자열 CHECK에 닿기 전에 거절한다.")
    void blankOpinionIsRejected() {
        assertThatThrownBy(() -> new ApprovalProcess(12L, ApprovalProcessType.SELF, PROCESSED_AT, "  ", SIGNATURE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("1000자를 넘는 의견은 거절한다.")
    void tooLongOpinionIsRejected() {
        String opinion = "가".repeat(1001);

        assertThatThrownBy(() -> new ApprovalProcess(12L, ApprovalProcessType.SELF, PROCESSED_AT, opinion, SIGNATURE))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
