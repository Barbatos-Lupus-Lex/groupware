package com.groupware.form;

import java.util.Objects;

public record FormTemplate(
        long formId,
        long formVersionId,
        String formName,
        FormTemplateFields template
) {

    public FormTemplate {
        Objects.requireNonNull(formName, "formName");
        Objects.requireNonNull(template, "template");
    }
}
