package com.groupware.document.persistence;

import org.apache.ibatis.annotations.Mapper;

@Mapper
interface DocumentHistoryMapper {
    int insert(DocumentHistoryInsert documentHistoryInsert);
}
