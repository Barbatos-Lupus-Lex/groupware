package com.groupware.document.service.box;

public record MyDocumentCounts(
        long totalCount,
        long draftCount,
        long inProgressCount,
        long completedCount,
        long rejectedCount
) {
}
