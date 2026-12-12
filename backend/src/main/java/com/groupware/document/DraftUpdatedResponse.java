package com.groupware.document;

import java.time.LocalDateTime;

public record DraftUpdatedResponse(
        int version,
        LocalDateTime workingSavedAt
) {
}
