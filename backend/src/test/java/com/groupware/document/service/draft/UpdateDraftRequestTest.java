package com.groupware.document.service.draft;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UpdateDraftRequestTest {

    @Test
    @DisplayName("제목의 앞뒤 공백을 생성자에서 지운다.")
    void stripsTitleInConstructor() {
        UpdateDraftRequest request = new UpdateDraftRequest(" 고친 제목 ", new WorkingContent("본문"), false, 0);

        assertThat(request.title()).isEqualTo("고친 제목");
    }
}
