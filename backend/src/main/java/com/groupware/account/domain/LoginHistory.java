package com.groupware.account.domain;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class LoginHistory {

    @Getter
    private Long loginHistoryId;

    private final Long accountId;
    private final LoginEventType loginEventType;
    private final LoginFailureType loginFailureType;
    private final Long sessionLoginHistoryId;
    @NonNull
    private final String ipAddress;
    @NonNull
    private final LocalDateTime createdAt;

    public static LoginHistory success(@NonNull Long accountId,
                                       String ipAddress,
                                       LocalDateTime createdAt) {
        return new LoginHistory(accountId, LoginEventType.SUCCESS, null, null ,ipAddress, createdAt);
    }

    public static LoginHistory failure(@NonNull Long accountId,
                                       @NonNull LoginFailureType failureType,
                                       String ipAddress,
                                       LocalDateTime createdAt
    ) {
        return new LoginHistory(accountId, LoginEventType.FAILURE, failureType, null ,ipAddress, createdAt);
    }

    public static LoginHistory unknownId(String ipAddress, LocalDateTime createdAt) {
        return new LoginHistory(null, LoginEventType.FAILURE, LoginFailureType.UNKNOWN_ID, null ,ipAddress, createdAt);
    }

    public static LoginHistory logout(@NonNull Long accountId,
                                      @NonNull Long sessionLoginHistoryId,
                                      String ipAddress,
                                      LocalDateTime createdAt
    ) {
        return new LoginHistory(accountId, LoginEventType.LOGOUT, null, sessionLoginHistoryId, ipAddress ,createdAt);
    }
}
