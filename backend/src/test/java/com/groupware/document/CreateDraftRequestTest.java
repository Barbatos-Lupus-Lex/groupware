package com.groupware.document;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class CreateDraftRequestTest {

    @Test
    @DisplayName("제목의 앞뒤 공백을 생성자에서 지운다.")
    void stripsTitleInConstructor() {
        CreateDraftRequest request = new CreateDraftRequest(1L, " 휴가 신청 ", new WorkingContent("본문"), false);
        assertThat(request.title()).isEqualTo("휴가 신청");
    }
}
