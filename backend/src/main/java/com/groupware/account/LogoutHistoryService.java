package com.groupware.account;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
class LogoutHistoryService {

    private final LoginHistoryRepository loginHistoryRepository;
    private final Clock clock;

    @Transactional
    void record(AuthenticatedAccount authenticatedAccount, String ipAddress) {
        LoginHistory logout = LoginHistory.logout(authenticatedAccount.accountId(), authenticatedAccount.loginHistoryId(), ipAddress, LocalDateTime.now(clock));
        loginHistoryRepository.save(logout);
    }
}
