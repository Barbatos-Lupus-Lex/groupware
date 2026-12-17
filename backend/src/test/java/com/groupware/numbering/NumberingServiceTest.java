package com.groupware.numbering;

import com.groupware.account.WithRegularAccount;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.OptionalInt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@WithRegularAccount
class NumberingServiceTest {

    private static final int PERIOD_YEAR = 2098;
    private static final NumberingKey HR_TEAM = new NumberingKey(NumberingType.DOCUMENT_REGISTRATION, 1L, PERIOD_YEAR);
    private static final NumberingKey TALENT_TEAM = new NumberingKey(NumberingType.DOCUMENT_REGISTRATION, 2L,
            PERIOD_YEAR);

    @Autowired
    private NumberingService numberingService;

    @Autowired
    private NumberingMapper numberingMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("준비하면 다음 번호가 1인 레코드가 생기고, 번호를 받을 때마다 1, 2로 이어진다.")
    void preparedKeyGivesNumbersInOrder() {
        numberingService.prepare(HR_TEAM);

        assertThat(numberingService.takeNext(HR_TEAM)).isEqualTo(OptionalInt.of(1));
        assertThat(numberingService.takeNext(HR_TEAM)).isEqualTo(OptionalInt.of(2));
        assertThat(nextNumberOf(HR_TEAM)).isEqualTo(3);
    }

    @Test
    @DisplayName("이미 준비된 키를 다시 준비해도 레코드는 하나이고, 번호는 처음으로 돌아가지 않는다.")
    void preparingAgainKeepsNumber() {
        numberingService.prepare(HR_TEAM);
        numberingService.takeNext(HR_TEAM);

        numberingService.prepare(HR_TEAM);

        assertThat(countOf(HR_TEAM)).isEqualTo(1);
        assertThat(numberingService.takeNext(HR_TEAM)).isEqualTo(OptionalInt.of(2));
    }

    @Test
    @DisplayName("준비하지 않은 키는 번호가 비어 있고, 다른 키의 번호에도 영향을 주지 않는다.")
    void unpreparedKeyGivesEmpty() {
        numberingService.prepare(HR_TEAM);

        assertThat(numberingService.takeNext(TALENT_TEAM)).isEmpty();
        assertThat(countOf(TALENT_TEAM)).isZero();
        assertThat(nextNumberOf(HR_TEAM)).isEqualTo(1);
    }

    @Test
    @DisplayName("같은 키로 채번 레코드를 두 번 넣으면 두 번째 INSERT는 DuplicateKeyException이다.")
    void insertingSameKeyTwiceThrowsDuplicateKey() {
        numberingMapper.insert(new NumberingInsert(HR_TEAM));

        assertThatThrownBy(() -> numberingMapper.insert(new NumberingInsert(HR_TEAM)))
                .isInstanceOf(DuplicateKeyException.class);
        assertThat(countOf(HR_TEAM)).isEqualTo(1);
    }

    private int nextNumberOf(NumberingKey key) {
        return jdbcTemplate.queryForObject("""
                SELECT next_number FROM numbering
                WHERE  numbering_type = ? AND scope_id = ? AND period_year = ?
                """, Integer.class, key.numberingType().name(), key.scopeId(), key.periodYear());
    }

    private int countOf(NumberingKey key) {
        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM numbering
                WHERE  numbering_type = ? AND scope_id = ? AND period_year = ?
                """, Integer.class, key.numberingType().name(), key.scopeId(), key.periodYear());
    }
}
