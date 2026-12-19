package com.groupware.document.service;

import java.util.List;

public record DocumentPage<T>(
        List<T> items,
        int page,
        int size,
        long totalCount
) {
}
