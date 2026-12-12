package com.groupware.document.service;

import jakarta.validation.constraints.NotNull;

record WorkingContent(
        @NotNull
        String body
) {
}
