package com.groupware.account;

import com.groupware.account.service.LogoutHistoryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class LogoutHistoryHandler implements LogoutHandler {

    private final LogoutHistoryService logoutHistoryService;

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, @Nullable Authentication authentication) {
        loggedInAccount(authentication)
                .ifPresent(
                        authenticatedAccount ->
                                record(authenticatedAccount,request.getRemoteAddr()));
    }

    private Optional<AuthenticatedAccount> loggedInAccount(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedAccount authenticatedAccount) {
            return Optional.of(authenticatedAccount);
        }
        return Optional.empty();
    }

    private void record(AuthenticatedAccount authenticatedAccount, String ipAddress) {
        try {
            logoutHistoryService.record(authenticatedAccount, ipAddress);
        } catch (RuntimeException e) {
            log.error("LOGOUT 기록 실패: accountId = {}", authenticatedAccount.accountId(), e);
        }
    }
}
