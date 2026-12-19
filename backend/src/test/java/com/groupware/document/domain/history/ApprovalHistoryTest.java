package com.groupware.document.domain.history;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ApprovalHistoryTest {

    @Test
    @DisplayName("상신처럼 결재 칸에서 일어나지 않은 사건은 칸 차례와 함께 남기지 않는다.")
    void nonApproverEventIsRejected() {
        assertThatThrownBy(() -> new ApprovalHistory(DocumentEventType.SUBMITTED, 1, 1L, 101L))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("칸 차례는 1부터 시작한다.")
    void stepStartsAtOne() {
        assertThatThrownBy(() -> new ApprovalHistory(DocumentEventType.APPROVED, 0, 12L, 101L))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
