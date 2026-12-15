package com.groupware.document.service;

import jakarta.validation.constraints.NotNull;

public record SubmitDocumentRequest(
        @NotNull
        Integer version
) {
}
