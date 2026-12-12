package com.groupware.document.service;

import java.time.LocalDateTime;

public record DraftCreatedResponse(
        long documentId,
        int version,
        LocalDateTime workingSavedAt
) {
}
