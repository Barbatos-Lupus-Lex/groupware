package com.groupware.document.domain.history;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentEventTypeTest {

    @ParameterizedTest
    @EnumSource(value = DocumentEventType.class, names = {"SUBMITTED", "RESUBMITTED", "FINAL_APPROVED"})
    @DisplayName("상신·재상신·최종 승인은 그때의 내용 지문을 처리 이력에 남긴다.")
    void eventWithContentHash(DocumentEventType eventType) {
        assertThat(eventType.carriesContentHash()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = DocumentEventType.class, names = {"APPROVED", "REJECTED", "WITHDRAWN"})
    @DisplayName("중간 승인·반려·회수는 내용 지문을 처리 이력에 남기지 않는다.")
    void eventWithoutContentHash(DocumentEventType eventType) {
        assertThat(eventType.carriesContentHash()).isFalse();
    }
}
