package com.groupware.account.persistence;

import com.groupware.account.domain.AccountType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
    @DisplayName("SYSTEM 계정처럼 password_hash가 Null이어도 AccountRow를 만들 수 있다.")
    void allowNullPasswordHash() {
        AccountRow row = new AccountRow(1L, AccountType.SYSTEM, null);
        assertThat(row.passwordHash()).isNull();
    }

    @Test
    @DisplayName("toString은 비밀번호 해시 값을 찍지 않고 있는지만 보인다.")
    void toStringHidesPasswordHash() {
        AccountRow regular = new AccountRow(1L, AccountType.REGULAR, "fake-hash");
        AccountRow system = new AccountRow(2L, AccountType.SYSTEM, null);

        assertThat(regular.toString())
                .doesNotContain("fake-hash")
                .contains("passwordHash=****");
        assertThat(system.toString()).contains("passwordHash=null");
    }
}
