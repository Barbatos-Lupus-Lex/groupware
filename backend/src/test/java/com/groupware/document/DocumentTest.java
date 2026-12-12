package com.groupware.document;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 스프링과 DB없이 Document의 규칙만 검증한다.
 */
public class DocumentTest {

    private static final LocalDateTime SAVED_AT = LocalDateTime.of(2026, 12, 12, 9, 0);
    private static final LocalDateTime EDITED_AT = LocalDateTime.of(2026, 12, 12, 10, 0);

    @Test
    @DisplayName("임시저장 문서를 연 뒤 다른 탭이나 기기에서 바뀐 것이 없으면(문서 version이 같으면), 내가 고쳐 보낸 제목, 본문, 긴급 여부와 고친 시각으로 바뀐다.")
    void editDraftChangesWorkingFields() {
        Document document = documentOf(DocumentStatus.DRAFT, 3);
        document.editDraft("고친 제목", "고친 본문", true, 3, EDITED_AT);

        assertThat(document.getTitle()).isEqualTo("고친 제목");
        assertThat(document.getBody()).isEqualTo("고친 본문");
        assertThat(document.isUrgent()).isTrue();
        assertThat(document.getWorkingSavedAt()).isEqualTo(EDITED_AT);
    }

    @Test
    @DisplayName("상신된 문서를 고치면 DOCUMENT_NOT_DRAFT로 거절하고 값은 그대로다.")
    void submittedDocumentCannotBeEdited() {
        Document document = documentOf(DocumentStatus.IN_PROGRESS, 3);

        assertThatThrownBy(() -> document.editDraft("고친 제목", "고친 본문", true, 3, EDITED_AT))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_DRAFT);
        assertThat(document.getTitle()).isEqualTo("원래 제목");
    }

    @Test
    @DisplayName("임시저장 문서를 연 뒤 다른 탭이나 기기에서 먼저 저장했으면(문서 version이 다르면) DOCUMENT_VERSION_CONFLICT로 거절한다.")
    void staleVersionIsRejected() {
        Document document = documentOf(DocumentStatus.DRAFT, 3);
        assertThatThrownBy(() -> document.editDraft("고친 제목", "고친 본문", true, 2, EDITED_AT))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_VERSION_CONFLICT);
    }

    @Test
    @DisplayName("상신된 문서를 옛 문서 version으로 고치면 이미 상신된 문서라는 이유를 먼저 알린다.")
    void notDraftIsCheckedBeforeVersion() {
        Document document = documentOf(DocumentStatus.IN_PROGRESS, 3);
        assertThatThrownBy(() -> document.editDraft("고친 제목", "고친 본문", true, 2, EDITED_AT))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DOCUMENT_NOT_DRAFT);

    }

    private Document documentOf(DocumentStatus status, int version) {
        DocumentRow row = new DocumentRow(7L, status, 1L, "원래 제목", 1L, "DEPARTMENT", false, "원래 본문", SAVED_AT, version);
        return Document.restore(row);
    }


}
