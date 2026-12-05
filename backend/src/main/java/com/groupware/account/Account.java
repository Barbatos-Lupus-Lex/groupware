package com.groupware.account;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class Account {

    @Getter
    @NonNull
    private final Long accountId;

    @NonNull
    private final AccountType accountType;

    @Getter
    private final String passwordHash;

    Optional<LoginFailureType> findLoginBlockReason() {
        return switch (accountType) {
            case REGULAR -> Optional.empty();
            case SYSTEM -> Optional.of(LoginFailureType.SYSTEM_ACCOUNT);
            case EMERGENCY -> throw new UnsupportedOperationException(
                    "EMERGENCY login is not supported yet"
            );
        };
    }
}
