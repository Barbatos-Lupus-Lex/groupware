package com.groupware.document;

import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

@Mapper
interface FormVersionQueryMapper {
    Optional<CurrentFormVersion> findCurrentByFormId(long formId);
}
