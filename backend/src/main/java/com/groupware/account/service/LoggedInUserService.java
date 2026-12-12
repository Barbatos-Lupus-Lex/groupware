package com.groupware.account.service;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LoggedInUserService {

    private final LoggedInUserQueryMapper loggedInUserQueryMapper;

    public LoggedInUserResponse getLoggedInUser(long accountId) {
        return loggedInUserQueryMapper.findByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
    }


}
