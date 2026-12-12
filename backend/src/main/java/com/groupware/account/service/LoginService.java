package com.groupware.account.service;

import com.groupware.account.domain.Account;
import com.groupware.account.domain.LoginFailureType;
import com.groupware.account.domain.LoginHistory;
import com.groupware.account.persistence.AccountRepository;
import com.groupware.account.persistence.LoginHistoryRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class LoginService {
    private final AccountRepository accountRepository;
    private final LoginHistoryRepository loginHistoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String dummyHash;

    LoginService(
            AccountRepository accountRepository,
            LoginHistoryRepository loginHistoryRepository,
            PasswordEncoder passwordEncoder,
            Clock clock
    ) {
        this.accountRepository = accountRepository;
        this.loginHistoryRepository = loginHistoryRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public LoginResult login(String loginId, String rawPassword, String ipAddress) {
        String normalizedLoginId = loginId.toLowerCase(Locale.ROOT);
        LocalDateTime now = LocalDateTime.now(clock);

        Optional<Account> found = accountRepository.findByLoginId(normalizedLoginId);
        if (found.isEmpty()) {
            return failUnknownId(rawPassword, ipAddress, now);
        }
        return loginWith(found.orElseThrow(), rawPassword, ipAddress, now);
    }


    private LoginResult loginWith(Account account, String rawPassword, String ipAddress, LocalDateTime now) {
        Optional<LoginFailureType> blockReason = account.findLoginBlockReason();
        if (blockReason.isPresent()) {
            compareWithDummyHash(rawPassword);
            return fail(account, blockReason.orElseThrow(), ipAddress, now);
        }

        if (!passwordEncoder.matches(rawPassword, account.getPasswordHash())) {
            return fail(account, LoginFailureType.WRONG_PASSWORD, ipAddress, now);
        }
        Long loginHistoryId = loginHistoryRepository.save(LoginHistory.success(account.getAccountId(), ipAddress, now));
        return LoginResult.success(account.getAccountId(), loginHistoryId);
    }

    private LoginResult fail(Account account, LoginFailureType failureType, String ipAddress, LocalDateTime now) {
        loginHistoryRepository.save(LoginHistory.failure(account.getAccountId(), failureType, ipAddress, now));
        return LoginResult.failure(failureType);
    }

    private LoginResult failUnknownId(String rawPassword, String ipAddress, LocalDateTime now) {
        compareWithDummyHash(rawPassword);
        loginHistoryRepository.save(LoginHistory.unknownId(ipAddress, now));
        return LoginResult.failure(LoginFailureType.UNKNOWN_ID);
    }

    private void compareWithDummyHash(String rawPassword) {
        passwordEncoder.matches(rawPassword, dummyHash);
    }



}
