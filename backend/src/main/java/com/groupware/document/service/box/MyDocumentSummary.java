package com.groupware.document.service.box;

import java.util.List;

public record MyDocumentSummary(
        MyDocumentCounts counts,
        List<MyDocumentItem> inProgressItems,
        List<MyDocumentItem> completedItems,
        List<MyDocumentItem> rejectedItems,
        List<MyDocumentItem> draftItems
) {
    static MyDocumentSummary empty() {
        MyDocumentCounts noDocuments = new MyDocumentCounts(0, 0, 0, 0, 0);
        return new MyDocumentSummary(noDocuments, List.of(), List.of(), List.of(), List.of());
    }
}
