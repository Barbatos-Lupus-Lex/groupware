package com.groupware.document.service;

import com.groupware.document.domain.CurrentFormVersion;
import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

@Mapper
interface FormVersionQueryMapper {
    Optional<CurrentFormVersion> findCurrentByFormId(long formId);
}
