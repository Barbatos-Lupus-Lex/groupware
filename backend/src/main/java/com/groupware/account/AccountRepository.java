package com.groupware.account;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
class AccountRepository {

    private final AccountMapper accountMapper;

    Optional<Account> findByLoginId(String loginId) {
        return accountMapper.findByLoginId(loginId)
                .map(row -> new Account(row.accountId(), row.accountType(), row.passwordHash()));
    }
}
