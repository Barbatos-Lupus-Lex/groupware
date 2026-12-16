package com.groupware.numbering;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.OptionalInt;

@Service
@RequiredArgsConstructor
public class NumberingService {

    private final NumberingMapper numberingMapper;

    public void prepare(NumberingKey key) {
        if (numberingMapper.exists(key.numberingType(), key.scopeId(), key.periodYear())) {
            return;
        }
        try {
            numberingMapper.insert(new NumberingInsert(key));
        } catch (DuplicateKeyException ignored) {
            // 같은 키의 레코드가 없음을 확인한 뒤, 동시에 들어온 다른 요청이 먼저 넣은 경우
            // 레코드가 있으면 준비는 끝난 것이므로 넘어간다
        }
    }

    public OptionalInt takeNext(NumberingKey key) {
        Optional<Integer> nextNumber = numberingMapper.findNextNumberForUpdate(key.numberingType(), key.scopeId(),
                key.periodYear());
        if (nextNumber.isEmpty()) {
            return OptionalInt.empty();
        }
        if (numberingMapper.advance(new NumberingAdvance(key)) != 1) {
            throw new IllegalStateException("잠가 읽은 채번 레코드의 번호를 올리지 못했습니다.");
        }
        return OptionalInt.of(nextNumber.get());
    }
}
