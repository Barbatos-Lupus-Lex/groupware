package com.groupware.document.persistence;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.Optional;

@Mapper
interface DocumentViewLogMapper {
    int insert(DocumentViewLogInsert documentViewLogInsert);

    Optional<LocalDateTime> findLastViewedAt(
            @Param("documentId") long documentId,
            @Param("submissionRound") Integer submissionRound,
            @Param("accountId") long accountId
    );
}
