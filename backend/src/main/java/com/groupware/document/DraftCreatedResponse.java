package com.groupware.document;

import java.time.LocalDateTime;

record DraftCreatedResponse(
        long documentId,
        int version,
        LocalDateTime workingSavedAt
) {
}
