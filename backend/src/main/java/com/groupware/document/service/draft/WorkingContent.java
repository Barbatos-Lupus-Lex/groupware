package com.groupware.document.service.draft;

import jakarta.validation.constraints.NotNull;

record WorkingContent(
        @NotNull
        String body
) {
}
