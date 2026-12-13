package com.groupware.account.service;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.account.domain.LoginHistory;
import com.groupware.account.persistence.LoginHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class LogoutHistoryService {

    private final LoginHistoryRepository loginHistoryRepository;
    private final Clock clock;

    @Transactional
    public void record(AuthenticatedAccount authenticatedAccount, String ipAddress) {
        LoginHistory logout = LoginHistory.logout(authenticatedAccount.accountId(), authenticatedAccount.loginHistoryId(), ipAddress, LocalDateTime.now(clock));
        loginHistoryRepository.save(logout);
    }
}
