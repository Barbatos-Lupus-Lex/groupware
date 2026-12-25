package com.groupware.document.service.box;

import java.util.List;

public record PendingApprovalPage(
        List<PendingApprovalItem> items,
        int page,
        int size,
        long totalCount,
        long unviewedCount
) {
}
