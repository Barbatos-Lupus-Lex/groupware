package com.groupware.account;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AccountQueryService {

    private final AccountQueryMapper accountQueryMapper;

    public Optional<Long> findEmployeeIdByAccountId(Long accountId) {
        return accountQueryMapper.findEmployeeIdByAccountId(accountId);
    }
}
