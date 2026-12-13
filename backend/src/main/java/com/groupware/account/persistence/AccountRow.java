package com.groupware.account.persistence;

import com.groupware.account.domain.AccountType;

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

    // 자동 toString은 해시를 그대로 찍으므로, 해시는 값 대신 있는지만 보이게 하기 위해 오버라이드 함
    @Override
    public String toString() {
        return "AccountRow[accountId=" + accountId
                + ", accountType=" + accountType
                + ", passwordHash=" + (passwordHash == null ? "null" : "****") + "]";
    }

}
