package com.groupware.document;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
class DocumentRepository {

    private final DocumentMapper documentMapper;

    public Long save(Document document) {
        documentMapper.insert(document);
        return document.getDocumentId();
    }

    Optional<Document> findByIdAndDrafter(long documentId, long drafterEmployeeId) {
        return documentMapper.findByIdAndDrafter(documentId, drafterEmployeeId)
                .map(row -> Document.restore(row));
    }

    int updateDraft(Document document) {
        int updatedRows = documentMapper.updateDraft(document);
        if (updatedRows != 1) {
            throw new BusinessException(ErrorCode.DOCUMENT_VERSION_CONFLICT);
        }

        return document.getVersion() + 1;
    }
}
