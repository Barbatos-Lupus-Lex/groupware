package com.groupware.account;

import java.util.Objects;

record LoginResult(Long accountId,
                   Long loginHistoryId,
                   LoginFailureType failureType) {
    LoginResult {

        boolean success = failureType == null;

        if (success) {
            Objects.requireNonNull(accountId, "accountId");
            Objects.requireNonNull(loginHistoryId, "loginHistoryId");
        } else if (accountId != null || loginHistoryId != null) {
            throw new IllegalArgumentException("failure result must not have ids");
        }
    }

    static LoginResult success(Long accountId, Long loginHistoryId) {
        return new LoginResult(accountId, loginHistoryId, null);
    }

    static LoginResult failure(LoginFailureType failureType) {
        return new LoginResult(null, null, failureType);
    }

    boolean isSuccess() {
        return failureType == null;
    }
}
