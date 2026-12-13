package com.groupware.account.persistence;

import com.groupware.account.domain.LoginHistory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LoginHistoryRepository {

    private final LoginHistoryMapper loginHistoryMapper;

    public Long save(LoginHistory loginHistory) {
        loginHistoryMapper.insert(loginHistory);
        return loginHistory.getLoginHistoryId();
    }
}
