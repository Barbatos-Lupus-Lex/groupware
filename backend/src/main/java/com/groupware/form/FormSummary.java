package com.groupware.form;

import java.util.Objects;

public record FormSummary(
        long formId,
        String formName
) {

    public FormSummary {
        Objects.requireNonNull(formName, "formName");
    }
}
