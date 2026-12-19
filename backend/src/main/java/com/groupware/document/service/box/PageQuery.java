package com.groupware.document.service.box;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record PageQuery(
        @Min(0)
        @Max(10_000)
        Integer page,

        @Min(1)
        @Max(50)
        Integer size
) {
    private static final int FIRST_PAGE = 0;
    private static final int DEFAULT_SIZE = 20;

    public PageQuery {
        if (page == null) {
            page = FIRST_PAGE;
        }
        if (size == null) {
            size = DEFAULT_SIZE;
        }
    }

    int offset() {
        return page * size;
    }
}
