package com.groupware.document.domain.value;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContentHashTest {

    private static final String CONTENT = "{\"body\":\"휴가 신청합니다\"}";
    private static final long FORM_VERSION_ID = 12L;
    private static final String RENDERER_VERSION = "R1";
    private static final String PRECOMPUTED = "73116193a31643e68b65f3643ab993971c07ef286c56c24c0e6d54938ef7e940";

    @Test
    @DisplayName("본문 '휴가 신청합니다', 양식 버전 12, 렌더러 R1로 만든 내용 해시는 미리 계산해 둔 값과 같다. 재료 규칙(줄바꿈 종류, 순서, 인코딩)이 바뀌면 이 테스트가 깨진다.")
    void sameAsPrecomputedValue() {
        ContentHash hash = ContentHash.of(CONTENT, FORM_VERSION_ID, RENDERER_VERSION);

        assertThat(hash.value()).isEqualTo(PRECOMPUTED);
    }

    @Test
    @DisplayName("상신한 뒤 누가 본문 끝에 마침표 하나만 더해도 내용 해시가 달라진다.")
    void changedContentChangesHash() {
        ContentHash hash = ContentHash.of("{\"body\":\"휴가 신청합니다.\"}", FORM_VERSION_ID, RENDERER_VERSION);

        assertThat(hash.value()).isNotEqualTo(PRECOMPUTED);
    }

    @Test
    @DisplayName("본문이 같아도 양식 버전이 12에서 13으로 바뀌면 내용 해시가 달라진다.")
    void changedFormVersionChangesHash() {
        ContentHash hash = ContentHash.of(CONTENT, 13L, RENDERER_VERSION);

        assertThat(hash.value()).isNotEqualTo(PRECOMPUTED);
    }

    @Test
    @DisplayName("본문과 양식 버전이 같아도 렌더러가 R1에서 R2로 바뀌면 내용 해시가 달라진다.")
    void changedRendererChangesHash() {
        ContentHash hash = ContentHash.of(CONTENT, FORM_VERSION_ID, "R2");

        assertThat(hash.value()).isNotEqualTo(PRECOMPUTED);
    }

    @Test
    @DisplayName("허용 범위의 양 끝 글자 0·9·a·f로만 된 64자는 내용 해시로 받는다.")
    void acceptsRangeEdgeCharacters() {
        String edges = "09af".repeat(16);

        ContentHash hash = new ContentHash(edges);

        assertThat(hash.value()).isEqualTo(edges);
    }

    @Test
    @DisplayName("값이 null이면 내용 해시를 만들지 않는다.")
    void rejectsNullValue() {
        assertThatThrownBy(() -> new ContentHash(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("16진수 글자만 있어도 64자보다 하나 적은 63자는 내용 해시로 받지 않는다.")
    void rejectsOneCharacterShorter() {
        String shorter = PRECOMPUTED.substring(0, 63);

        assertThatThrownBy(() -> new ContentHash(shorter))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("16진수 글자만 있어도 64자보다 하나 많은 65자는 내용 해시로 받지 않는다.")
    void rejectsOneCharacterLonger() {
        String longer = PRECOMPUTED + "0";

        assertThatThrownBy(() -> new ContentHash(longer))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("끝에 줄바꿈이 붙은 값은 줄바꿈을 지워서 받지 않고 거절한다.")
    void rejectsTrailingNewline() {
        String withNewline = PRECOMPUTED + "\n";

        assertThatThrownBy(() -> new ContentHash(withNewline))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("같은 해시라도 대문자로 적은 값은 내용 해시로 받지 않는다. DB의 CHECK도 소문자만 받는다.")
    void rejectsUppercaseHash() {
        String uppercase = PRECOMPUTED.toUpperCase(Locale.ROOT);

        assertThatThrownBy(() -> new ContentHash(uppercase))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(chars = {'/', ':', '`', 'g'})
    @DisplayName("0~9·a~f 바로 바깥 글자(/ : ` g)가 하나만 섞여도 내용 해시로 받지 않는다.")
    void rejectsCharacterJustOutsideRange(char outside) {
        String value = outside + PRECOMPUTED.substring(1);

        assertThatThrownBy(() -> new ContentHash(value))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
