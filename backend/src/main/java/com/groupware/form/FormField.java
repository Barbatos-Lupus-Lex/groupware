package com.groupware.form;

import java.util.Objects;

public record FormField(
        String key,
        String label,
        String type,
        Boolean required,
        Integer maxLength
) {

    private static final int SMALLEST_MAX_LENGTH = 1;

    public FormField {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(required, "required");
        if (key.isBlank() || label.isBlank() || type.isBlank()) {
            throw new IllegalArgumentException("양식 칸의 key·label·type은 비어 있을 수 없습니다.");
        }
        if (maxLength != null && maxLength < SMALLEST_MAX_LENGTH) {
            throw new IllegalArgumentException("양식 칸의 maxLength는 1 이상이어야 합니다: " + maxLength);
        }
    }
}
