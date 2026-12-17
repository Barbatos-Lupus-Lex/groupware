package com.groupware.numbering;

import lombok.Getter;

import java.time.LocalDateTime;

@Getter
class NumberingInsert {

    private final NumberingType numberingType;
    private final long scopeId;
    private final int periodYear;

    private LocalDateTime createdAt;
    private Long createdBy;
    private LocalDateTime updatedAt;
    private Long updatedBy;

    NumberingInsert(NumberingKey key) {
        this.numberingType = key.numberingType();
        this.scopeId = key.scopeId();
        this.periodYear = key.periodYear();
    }
}
