package com.groupware.document.service.submit;

import jakarta.validation.constraints.NotNull;

public record SubmitDocumentRequest(
        @NotNull
        Integer version
) {
}
