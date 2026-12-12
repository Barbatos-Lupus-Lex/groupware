package com.groupware.document;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
interface DocumentMapper {
    int insert(Document document);

    Optional<DocumentRow> findByIdAndDrafter(
            @Param("documentId") long documentId,
            @Param("drafterEmployeeId") long drafterEmployeeId
    );

    int updateDraft(Document document);
}
