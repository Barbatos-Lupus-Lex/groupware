package com.groupware.account.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.common.CurrentAccountProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
class SecurityContextCurrentAccountProvider implements CurrentAccountProvider {

    @Override
    public Long currentAccountId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.isAuthenticated() && authentication.getPrincipal() instanceof AuthenticatedAccount account) {
            return account.accountId();
        }
        throw new IllegalStateException(
                "로그인 정보 없이 등록자/수정자를 채우려 했습니다. 로그인 없이 쓰는 작업은 SYSTEM 실행으로 감싸야 합니다."
        );
    }
}

