package com.groupware.account.domain;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class Account {

    @Getter
    @NonNull
    private final Long accountId;

    @NonNull
    private final AccountType accountType;

    @Getter
    private final String passwordHash;

    public Optional<LoginFailureType> findLoginBlockReason() {
        return switch (accountType) {
            case REGULAR -> Optional.empty();
            case SYSTEM -> Optional.of(LoginFailureType.SYSTEM_ACCOUNT);
            case EMERGENCY -> throw new UnsupportedOperationException(
                    "EMERGENCY login is not supported yet"
            );
        };
    }
}
