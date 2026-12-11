package com.groupware.account;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

import java.util.List;

@RequiredArgsConstructor
class WithRegularAccountSecurityContextFactory implements WithSecurityContextFactory<WithRegularAccount> {

    private static final String FIRST_REGULAR_ACCOUNT_SQL =
            "SELECT MIN(account_id) FROM account WHERE account_type = 'REGULAR'";
    private static final Long SESSION_LOGIN_HISTORY_ID = 1L;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public SecurityContext createSecurityContext(WithRegularAccount annotation) {
        Long accountId = jdbcTemplate.queryForObject(FIRST_REGULAR_ACCOUNT_SQL, Long.class);
        if (accountId == null) {
            throw new IllegalStateException("일반 계정이 없습니다. 테스트용 사원, 계정 데이터를 먼저 넣으세요");
        }
        AuthenticatedAccount principal = new AuthenticatedAccount(accountId, SESSION_LOGIN_HISTORY_ID);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of()));
        return context;
    }
}
