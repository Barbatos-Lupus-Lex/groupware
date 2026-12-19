package com.groupware.document.service.draft;

import java.time.LocalDateTime;

public record DraftUpdatedResponse(
        int version,
        LocalDateTime workingSavedAt
) {
}
