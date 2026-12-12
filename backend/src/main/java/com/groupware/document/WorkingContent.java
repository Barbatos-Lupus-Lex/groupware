package com.groupware.document;

import jakarta.validation.constraints.NotNull;

record WorkingContent(
        @NotNull
        String body
) {
}
