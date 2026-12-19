package com.groupware.document.domain.history;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentHistoryTest {

    private static final long ACTOR_EMPLOYEE_ID = 1L;
    private static final long SESSION_LOGIN_HISTORY_ID = 101L;
    private static final String WITHDRAWAL_REASON = "첨부 자료를 빠뜨렸습니다";

    @ParameterizedTest
    @EnumSource(value = DocumentEventType.class, names = {"SUBMITTED", "RESUBMITTED", "WITHDRAWN"})
    @DisplayName("상신·재상신·회수처럼 결재 칸 밖에서 일어난 사건은 칸 차례 없이 처리 이력으로 남긴다.")
    void eventOutsideStepNeedsNoStep(DocumentEventType eventType) {
        DocumentHistory history = new DocumentHistory(eventType, ACTOR_EMPLOYEE_ID, SESSION_LOGIN_HISTORY_ID);

        assertThat(history.documentEventType()).isEqualTo(eventType);
    }

    @ParameterizedTest
    @EnumSource(value = DocumentEventType.class, names = {"APPROVED", "FINAL_APPROVED", "REJECTED"})
    @DisplayName("승인·최종 승인·반려처럼 결재 칸에서 일어난 사건은 칸 차례 없이 처리 이력으로 남기지 않는다.")
    void stepEventIsRejectedWithoutStep(DocumentEventType eventType) {
        assertThatThrownBy(() -> new DocumentHistory(eventType, ACTOR_EMPLOYEE_ID, SESSION_LOGIN_HISTORY_ID))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("회수 이력은 기안자가 적은 사유를 그대로 남긴다.")
    void withdrawalKeepsReason() {
        DocumentHistory history = new DocumentHistory(DocumentEventType.WITHDRAWN, ACTOR_EMPLOYEE_ID,
                SESSION_LOGIN_HISTORY_ID, WITHDRAWAL_REASON);

        assertThat(history.reason()).isEqualTo(WITHDRAWAL_REASON);
    }

    @Test
    @DisplayName("상신 이력에는 사유를 남기지 않는다. 사유는 회수에만 남긴다.")
    void reasonIsOnlyForWithdrawal() {
        assertThatThrownBy(() -> new DocumentHistory(DocumentEventType.SUBMITTED, ACTOR_EMPLOYEE_ID,
                SESSION_LOGIN_HISTORY_ID, WITHDRAWAL_REASON))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("공백뿐인 회수 사유는 받지 않는다. DB도 빈 사유를 거절한다.")
    void blankReasonIsRefused() {
        assertThatThrownBy(() -> new DocumentHistory(DocumentEventType.WITHDRAWN, ACTOR_EMPLOYEE_ID,
                SESSION_LOGIN_HISTORY_ID, "   "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
