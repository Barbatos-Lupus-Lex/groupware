package com.groupware.account;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

import java.util.List;

@RequiredArgsConstructor
class WithFirstAdminSecurityContextFactory implements WithSecurityContextFactory<WithFirstAdmin> {

    private static final String FIRST_ADMIN_SQL = "SELECT MIN(account_id) FROM account";
    private static final Long SESSION_LOGIN_HISTORY_ID = 1L;

    private final JdbcTemplate jdbcTemplate;

    @Override
    public SecurityContext createSecurityContext(WithFirstAdmin annotation) {
        Long accountId = jdbcTemplate.queryForObject(FIRST_ADMIN_SQL, Long.class);
        if (accountId == null) {
            throw new IllegalStateException("첫 관리자 계정이 없습니다. 회사 개설 스크립트를 먼저 실행하세요");
        }
        AuthenticatedAccount principal = new AuthenticatedAccount(accountId, SESSION_LOGIN_HISTORY_ID);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of()));
        return context;
    }
}
