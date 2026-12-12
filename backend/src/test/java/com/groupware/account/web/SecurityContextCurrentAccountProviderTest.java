package com.groupware.account.web;

import com.groupware.account.AuthenticatedAccount;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityContextCurrentAccountProviderTest {

    private final SecurityContextCurrentAccountProvider provider = new SecurityContextCurrentAccountProvider();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("로그인 정보가 없으면 오류로 멈춘다")
    void emptyContextThrows() {
        assertThatThrownBy(() -> provider.currentAccountId())
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("로그인한 계정이 있으면 그 계정 번호를 돌려준다")
    void returnLoggedInAccountId() {
        AuthenticatedAccount principal = new AuthenticatedAccount(7L, 100L);
        setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of()));
        assertThat(provider.currentAccountId()).isEqualTo(7L);
    }

    @Test
    @DisplayName("익명 사용자면 오류로 멈춘다")
    void anonymousThrows() {
        setAuthentication(new AnonymousAuthenticationToken(
                "test-key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")
        ));
        Assertions.assertThatThrownBy(() -> provider.currentAccountId())
                .isInstanceOf(IllegalStateException.class);
    }

    private void setAuthentication(Authentication authentication) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
    }


}
