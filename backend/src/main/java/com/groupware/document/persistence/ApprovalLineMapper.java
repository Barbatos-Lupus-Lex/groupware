package com.groupware.document.persistence;

import org.apache.ibatis.annotations.Mapper;

@Mapper
interface ApprovalLineMapper {
    int insert(ApprovalLineInsert approvalLineInsert);
}
