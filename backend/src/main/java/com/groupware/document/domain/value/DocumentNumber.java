package com.groupware.document.domain.value;

import java.util.Objects;

public record DocumentNumber(
        String departmentName,
        int year,
        int sequence
) {
    public DocumentNumber {
        Objects.requireNonNull(departmentName, "departmentName");
        if (departmentName.isBlank()) {
            throw new IllegalArgumentException("문서 번호의 부서 이름은 비어 있을 수 없습니다.");
        }
        if (year < 1000 || year > 9999) {
            throw new IllegalArgumentException("문서 번호의 연도는 네 자리여야 합니다.");
        }
        if (sequence < 1) {
            throw new IllegalArgumentException("문서 번호의 일련번호는 1부터 시작합니다.");
        }
    }

    public String value() {
        return String.format("%s-%d-%04d", departmentName, year, sequence);
    }
}
