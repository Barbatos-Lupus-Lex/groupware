package com.groupware.document.domain.value;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class DocumentNumberTest {

    @Test
    @DisplayName("문서 번호는 부서명-연도-일련번호이고, 일련번호는 네 자리를 0으로 채우며 1만부터는 그대로 늘어난다.")
    void formatsDepartmentYearAndSequence() {
        assertThat(new DocumentNumber("인사팀", 2026, 42).value()).isEqualTo("인사팀-2026-0042");
        assertThat(new DocumentNumber("인사팀", 2026, 10000).value()).isEqualTo("인사팀-2026-10000");
    }

    @Test
    @DisplayName("부서 이름이 비었거나, 연도가 네 자리가 아니거나, 일련번호가 1보다 작으면 만들 수 없다.")
    void rejectsInvalidParts() {
        assertThatThrownBy(() -> new DocumentNumber(" ", 2026, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DocumentNumber("인사팀", 999, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DocumentNumber("인사팀", 2026, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
