package com.groupware.document;

import org.apache.ibatis.annotations.Mapper;

@Mapper
interface DocumentMapper {
    int insert(Document document);
}
