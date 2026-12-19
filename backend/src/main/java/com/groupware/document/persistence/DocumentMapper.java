package com.groupware.document.persistence;

import com.groupware.document.domain.Document;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
interface DocumentMapper {
    int insert(Document document);

    Optional<DocumentRow> findById(long documentId);

    Optional<DocumentRow> findForView(long documentId);

    Optional<Long> findManagingDepartmentId(long documentId);

    Optional<DocumentRow> findByIdAndDrafter(
            @Param("documentId") long documentId,
            @Param("drafterEmployeeId") long drafterEmployeeId
    );

    int updateDraft(Document document);

    int updateSubmission(Document document);

    int updateCompletion(DocumentCompletedUpdate documentCompletedUpdate);

    int updateRejection(DocumentRejectedUpdate documentRejectedUpdate);

    int updateWithdrawal(DocumentWithdrawnUpdate documentWithdrawnUpdate);
}
