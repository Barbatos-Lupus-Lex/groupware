package com.groupware.account;

import java.io.Serializable;

public record AuthenticatedAccount(
        long accountId,
        long loginHistoryId
) implements Serializable {

    public AuthenticatedAccount {
        if (accountId <= 0) {
            throw new IllegalArgumentException("accountId는 양수여야 한다.");
        }
        if (loginHistoryId <= 0) {
            throw new IllegalArgumentException("loginHistoryId는 양수여야 한다.");
        }
    }
}
