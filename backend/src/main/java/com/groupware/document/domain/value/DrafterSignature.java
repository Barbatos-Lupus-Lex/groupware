package com.groupware.document.domain.value;

import java.util.Objects;

public record DrafterSignature(
        String name,
        String departmentName,
        String gradeName,
        String dutyName
) {
    public DrafterSignature {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(departmentName, "departmentName");
        Objects.requireNonNull(gradeName, "gradeName");

        if (name.isBlank()) {
            throw new IllegalArgumentException("기안자 이름이 비어 있습니다.");
        }
        if (departmentName.isBlank()) {
            throw new IllegalArgumentException("기안자 부서명이 비어 있습니다.");
        }
        if (gradeName.isBlank()) {
            throw new IllegalArgumentException("기안자 직급명이 비어 있습니다.");
        }
        if (dutyName != null && dutyName.isBlank()) {
            throw new IllegalArgumentException("기안자 직책 이름이 비어 있습니다.");
        }
    }


}
