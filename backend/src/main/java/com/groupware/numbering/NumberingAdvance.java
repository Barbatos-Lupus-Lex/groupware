package com.groupware.numbering;

import lombok.Getter;

import java.time.LocalDateTime;

@Getter
class NumberingAdvance {

    private final NumberingType numberingType;
    private final long scopeId;
    private final int periodYear;

    private LocalDateTime updatedAt;
    private Long updatedBy;

    NumberingAdvance(NumberingKey key) {
        this.numberingType = key.numberingType();
        this.scopeId = key.scopeId();
        this.periodYear = key.periodYear();
    }
}
