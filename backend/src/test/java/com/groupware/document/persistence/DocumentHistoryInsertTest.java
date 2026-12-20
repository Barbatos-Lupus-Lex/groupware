package com.groupware.document.persistence;

import com.groupware.document.domain.history.ApprovalHistory;
import com.groupware.document.domain.history.DocumentEventType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentHistoryInsertTest {

    private static final long DOCUMENT_ID = 7L;
    private static final int SUBMISSION_ROUND = 1;
    private static final long ACTOR_EMPLOYEE_ID = 12L;
    private static final long SESSION_LOGIN_HISTORY_ID = 101L;
    private static final String VERSION_CONTENT_HASH = "a".repeat(64);

    @Test
    @DisplayName("중간 승인 이력은 칸 차례를 담고, 버전의 지문을 넘겨받아도 지문을 담지 않는다.")
    void approvedHistoryKeepsStepWithoutContentHash() {
        ApprovalHistory history = new ApprovalHistory(DocumentEventType.APPROVED, 2, ACTOR_EMPLOYEE_ID,
                SESSION_LOGIN_HISTORY_ID);

        DocumentHistoryInsert insert = DocumentHistoryInsert.approval(DOCUMENT_ID, SUBMISSION_ROUND, history,
                VERSION_CONTENT_HASH);

        assertThat(insert.getStep()).isEqualTo(2);
        assertThat(insert.getContentHash()).isNull();
    }

    @Test
    @DisplayName("최종 승인 이력은 버전의 지문을 담는다.")
    void finalApprovedHistoryKeepsContentHash() {
        ApprovalHistory history = new ApprovalHistory(DocumentEventType.FINAL_APPROVED, 3, ACTOR_EMPLOYEE_ID,
                SESSION_LOGIN_HISTORY_ID);

        DocumentHistoryInsert insert = DocumentHistoryInsert.approval(DOCUMENT_ID, SUBMISSION_ROUND, history,
                VERSION_CONTENT_HASH);

        assertThat(insert.getContentHash()).isEqualTo(VERSION_CONTENT_HASH);
    }

    @Test
    @DisplayName("최종 승인 이력에 지문이 없으면 DB에 보내기 전에 거절한다.")
    void finalApprovedHistoryWithoutContentHashIsRejected() {
        ApprovalHistory history = new ApprovalHistory(DocumentEventType.FINAL_APPROVED, 3, ACTOR_EMPLOYEE_ID,
                SESSION_LOGIN_HISTORY_ID);

        assertThatThrownBy(() -> DocumentHistoryInsert.approval(DOCUMENT_ID, SUBMISSION_ROUND, history, null))
                .isInstanceOf(NullPointerException.class);
    }
}
