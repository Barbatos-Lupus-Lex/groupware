package com.groupware.document.domain;

public record CurrentFormVersion(
        long formVersionId,
        String disclosureScopeType
) {
}
