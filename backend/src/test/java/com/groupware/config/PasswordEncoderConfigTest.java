package com.groupware.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig(PasswordEncoderConfig.class)
class PasswordEncoderConfigTest {

    private static final String RAW_PASSWORD = "test-password-for-encoder";
    private static final String OTHER_PASSWORD = "other-password-for-encoder";
    private static final String EXPECTED_PREFIX = "{argon2}$argon2id$v=19$m=19456,t=2,p=1$";

    private final PasswordEncoder passwordEncoder;

    @Autowired
    PasswordEncoderConfigTest(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Test
    @DisplayName("해시가 {argon2} id와 정한 설정값으로 시작한다.")
    void encodeStartsWithArgon2idSettings() {
        String encoded = passwordEncoder.encode(RAW_PASSWORD);
        assertThat(encoded).startsWith(EXPECTED_PREFIX);
    }

    @Test
    @DisplayName("같은 비밀번호는 맞다고 판단한다.")
    void matchesSamePassword() {
        String encoded = passwordEncoder.encode(RAW_PASSWORD);
        assertThat(passwordEncoder.matches(RAW_PASSWORD, encoded)).isTrue();
    }

    @Test
    @DisplayName("다른 비밀번호는 틀리다고 판단한다")
    void doesNotMatchDifferentPassword() {
        String encoded = passwordEncoder.encode(RAW_PASSWORD);
        assertThat(passwordEncoder.matches(OTHER_PASSWORD, encoded)).isFalse();
    }
}
