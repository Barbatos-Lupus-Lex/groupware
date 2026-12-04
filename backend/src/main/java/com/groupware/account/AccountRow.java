package com.groupware.account;

/**
 * AccountRepository가 Account로 바꾼다.
 * 로그인에 필요한 컬럼만 담는다
 * @param accountId
 * @param accountType
 * @param passwordHash
 */
record AccountRow(
        Long accountId,
        AccountType accountType,
        String passwordHash
) {
}
