package com.groupware.form;

import java.util.Objects;

public record CurrentFormVersion(
        long formId,
        long formVersionId,
        String disclosureScopeType
) {
    public CurrentFormVersion {
        Objects.requireNonNull(disclosureScopeType, "disclosureScopeType");
    }
}
