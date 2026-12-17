package com.groupware.numbering;

import java.util.Objects;

public record NumberingKey(
        NumberingType numberingType,
        long scopeId,
        int periodYear
) {
    public NumberingKey {
        Objects.requireNonNull(numberingType, "numberingType");
        if (scopeId < 0) {
            throw new IllegalArgumentException("채번 단위는 0 이상이어야 합니다.");
        }
        if (periodYear != 0 && (periodYear < 1000 || periodYear > 9999)) {
            throw new IllegalArgumentException("채번 기간은 0이거나 네 자리 연도여야 합니다.");
        }
    }
}
