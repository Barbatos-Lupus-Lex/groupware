package com.groupware.form;

import java.util.List;
import java.util.Objects;

public record FormTemplateFields(List<FormField> fields) {

    public FormTemplateFields {
        Objects.requireNonNull(fields, "fields");
        if (fields.isEmpty()) {
            throw new IllegalArgumentException("양식 틀에 칸이 하나도 없습니다.");
        }
        fields = List.copyOf(fields);
    }
}
