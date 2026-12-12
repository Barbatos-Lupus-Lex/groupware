package com.groupware.document.service;

import java.time.LocalDateTime;

public record DraftUpdatedResponse(
        int version,
        LocalDateTime workingSavedAt
) {
}
