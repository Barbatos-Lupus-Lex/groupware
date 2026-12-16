package com.groupware.document.persistence;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
interface DocumentVersionMapper {
    int insert(DocumentVersionInsert documentVersionInsert);

    Optional<String> findContentHash(
            @Param("documentId") long documentId,
            @Param("submissionRound") int submissionRound
    );
}
