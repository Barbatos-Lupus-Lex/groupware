package com.groupware.document.persistence;

import org.apache.ibatis.annotations.Mapper;

@Mapper
interface DocumentVersionMapper {
    int insert(DocumentVersionInsert documentVersionInsert);
}
