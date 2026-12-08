package com.groupware.common;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuditTestGradeMapper {

    int insert(GradeRow row);

    int updateName(GradeRow row);
}
