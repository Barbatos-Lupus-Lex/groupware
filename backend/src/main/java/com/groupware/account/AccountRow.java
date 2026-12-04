package com.groupware.account;

import java.util.Objects;

/**
 * AccountRepository가 Account로 바꾼다.
 * 로그인에 필요한 컬럼만 담는다
 * @param accountId Null 이면 만들 수 없다.
 * @param accountType Null 이면 만들 수 없다.
 * @param passwordHash System 계정은 Null이다.
 */
record AccountRow(
        Long accountId,
        AccountType accountType,
        String passwordHash
) {

    AccountRow {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(accountType, "accountType");
    }

}
