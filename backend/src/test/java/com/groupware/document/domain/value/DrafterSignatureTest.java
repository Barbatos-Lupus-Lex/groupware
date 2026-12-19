package com.groupware.document.domain.value;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DrafterSignatureTest {

    @Test
    @DisplayName("보직이 없는 사원이 상신하면 직책 칸을 비운 채(null) 서명 복사본을 만든다.")
    void dutyNameCanBeEmpty() {
        DrafterSignature signature = new DrafterSignature("박대리", "영업1팀", "대리", null);

        assertThat(signature.dutyName()).isNull();
    }

    @Test
    @DisplayName("이름이 공백뿐이면 서명 복사본으로 받지 않는다.")
    void blankNameIsRejected() {
        assertThatThrownBy(() -> new DrafterSignature(" ", "영업1팀", "대리", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("직책 칸이 빈 글자면 받지 않는다. 보직이 없을 때는 빈 글자가 아니라 null로 비운다.")
    void blankDutyNameIsRejected() {
        assertThatThrownBy(() -> new DrafterSignature("박대리", "영업1팀", "대리", ""))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
