package com.groupware.document;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DocumentRepository {

    private final DocumentMapper documentMapper;

    public Long save(Document document) {
        documentMapper.insert(document);
        return document.getDocumentId();
    }
}
