package com.groupware.numbering;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NumberingServicePrepareTest {

    private static final NumberingKey HR_TEAM = new NumberingKey(NumberingType.DOCUMENT_REGISTRATION, 1L, 2098);

    @Test
    @DisplayName("다른 요청이 먼저 넣어 INSERT가 1062를 받으면 준비는 예외 없이 끝난다.")
    void duplicateKeyOnInsertIsIgnored() {
        NumberingMapper numberingMapper = mock(NumberingMapper.class);
        when(numberingMapper.exists(HR_TEAM.numberingType(), HR_TEAM.scopeId(), HR_TEAM.periodYear()))
                .thenReturn(false);
        when(numberingMapper.insert(any(NumberingInsert.class)))
                .thenThrow(new DuplicateKeyException("같은 키의 채번 레코드가 이미 있습니다."));
        NumberingService numberingService = new NumberingService(numberingMapper);

        assertThatCode(() -> numberingService.prepare(HR_TEAM)).doesNotThrowAnyException();
        verify(numberingMapper, times(1)).insert(any(NumberingInsert.class));
    }
}
