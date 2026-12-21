package com.groupware.document.service.draft;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
interface DraftQueryMapper {

    Optional<DraftRow> findEditableDraft(@Param("documentId") long documentId,
                                         @Param("drafterEmployeeId") long drafterEmployeeId);
}
