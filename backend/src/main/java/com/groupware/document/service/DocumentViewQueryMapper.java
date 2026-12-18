package com.groupware.document.service;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Optional;

@Mapper
interface DocumentViewQueryMapper {

    Optional<DocumentViewHeader> findHeader(long documentId);

    List<DocumentViewApprovalLine> findApprovalLines(long documentId);
}
