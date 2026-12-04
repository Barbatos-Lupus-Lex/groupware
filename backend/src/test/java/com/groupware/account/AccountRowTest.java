package com.groupware.account;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;

class AccountRowTest {
    @Test
    @DisplayName("account_id가 Null 이면 AccountRow를 만들 수 없다.")
    void rejectsNullAccountId() {
        assertThatThrownBy(() -> new AccountRow(null, AccountType.SYSTEM, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("accountId");
    }

    @Test
    @DisplayName("account_type이 Null이라면 AccountRow를 만들 수 없다.")
    void rejectsNullAccountType() {
        assertThatThrownBy(() -> new AccountRow(1L, null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("accountType");
    }

    @Test
    @DisplayName("password_hash가 Null이어도 AccoutnRow를 만들 수 있다. - SYSTEM계정은")
    void allowNullPasswordHash() {
        AccountRow row = new AccountRow(1L, AccountType.SYSTEM, null);
        assertThat(row.passwordHash()).isNull();
    }
}
