package com.groupware.account;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class LoggedInUserService {

    private final LoggedInUserQueryMapper loggedInUserQueryMapper;

    LoggedInUserResponse getLoggedInUser(long accountId) {
        return loggedInUserQueryMapper.findByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
    }


}
