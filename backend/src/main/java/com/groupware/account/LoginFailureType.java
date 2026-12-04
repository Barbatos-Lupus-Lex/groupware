package com.groupware.account;

public enum LoginFailureType {
    UNKNOWN_ID,
    WRONG_PASSWORD,
    WRONG_RECOVERY_CODE,
    LOCKED,
    TERMINATED,
    NOT_YET_JOINED,
    SYSTEM_ACCOUNT
}
