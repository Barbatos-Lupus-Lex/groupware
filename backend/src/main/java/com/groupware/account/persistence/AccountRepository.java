package com.groupware.account.persistence;

import com.groupware.account.domain.Account;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class AccountRepository {

    private final AccountMapper accountMapper;

    public Optional<Account> findByLoginId(String loginId) {
        return accountMapper.findByLoginId(loginId)
                .map(row -> new Account(row.accountId(), row.accountType(), row.passwordHash()));
    }
}
