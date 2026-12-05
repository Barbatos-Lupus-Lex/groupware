package com.groupware.account;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class LoginHistoryRepository {

    private final LoginHistoryMapper loginHistoryMapper;

    Long save(LoginHistory loginHistory) {
        loginHistoryMapper.insert(loginHistory);
        return loginHistory.getLoginHistoryId();
    }
}
