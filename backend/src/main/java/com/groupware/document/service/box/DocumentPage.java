package com.groupware.document.service.box;

import java.util.List;

public record DocumentPage<T>(
        List<T> items,
        int page,
        int size,
        long totalCount
) {
}
