package com.groupware.document.service.draft;

import java.time.LocalDateTime;

public record DraftCreatedResponse(
        long documentId,
        int version,
        LocalDateTime workingSavedAt
) {
}
