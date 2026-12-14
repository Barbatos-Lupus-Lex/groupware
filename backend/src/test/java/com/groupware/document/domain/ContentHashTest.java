package com.groupware.document.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 스프링과 DB 없이 내용 해시의 재료 규칙(해시재료-나)만 검증한다.
 */
class ContentHashTest {

    private static final String CONTENT = "{\"body\":\"휴가 신청합니다\"}";
    private static final long FORM_VERSION_ID = 12L;
    private static final String RENDERER_VERSION = "R1";

    // 재료 '{"body":"휴가 신청합니다"}' + LF + '12' + LF + 'R1'(39바이트)의 SHA-256이다.
    // 자바 밖에서도 같은 값이 나온다: Git Bash에서 printf '%s\n%s\n%s' '{"body":"휴가 신청합니다"}' 12 R1 | sha256sum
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

    @ParameterizedTest
    @ValueSource(strings = {
            // 대문자
            "73116193A31643E68B65F3643AB993971C07EF286C56C24C0E6D54938EF7E940",
            // 63자
            "73116193a31643e68b65f3643ab993971c07ef286c56c24c0e6d54938ef7e94",
            // 16진수가 아닌 글자(g)
            "g3116193a31643e68b65f3643ab993971c07ef286c56c24c0e6d54938ef7e940",
            // 끝에 줄바꿈이 붙은 값(65자). ^$를 붙여 find()로 바꾸면 통과해 버리는 값이다
            "73116193a31643e68b65f3643ab993971c07ef286c56c24c0e6d54938ef7e940\n"
    })
    @DisplayName("소문자 16진수 64자가 아닌 값(대문자, 63자, 16진수가 아닌 글자, 끝 줄바꿈)은 내용 해시로 받지 않는다.")
    void rejectsMalformedValue(String value) {
        assertThatThrownBy(() -> new ContentHash(value))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

