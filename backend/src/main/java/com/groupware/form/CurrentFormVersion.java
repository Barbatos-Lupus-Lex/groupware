package com.groupware.form;

import java.util.Objects;

//지금 사용하는 양식의 최신 버전을 확인하기 위해 만든 레코드
public record CurrentFormVersion(
        long formId,
        long formVersionId,
        String disclosureScopeType
) {
    public CurrentFormVersion {
        Objects.requireNonNull(disclosureScopeType, "disclosureScopeType");
    }
}
