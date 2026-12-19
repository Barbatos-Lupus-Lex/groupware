package com.groupware.document.domain.value;

import java.util.Objects;

public record ApproverSignature(
        String name,
        String departmentName,
        String gradeName,
        String dutyName
) {
    public ApproverSignature {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(departmentName, "departmentName");
        Objects.requireNonNull(gradeName, "gradeName");

        if (name.isBlank()) {
            throw new IllegalArgumentException("결재자 이름이 비어 있습니다.");
        }
        if (departmentName.isBlank()) {
            throw new IllegalArgumentException("결재자 부서명이 비어 있습니다.");
        }
        if (gradeName.isBlank()) {
            throw new IllegalArgumentException("결재자 직급명이 비어 있습니다.");
        }
        if (dutyName != null && dutyName.isBlank()) {
            throw new IllegalArgumentException("결재자 직책 이름이 비어 있습니다.");
        }
    }
}
