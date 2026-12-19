package com.groupware.form;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Mapper
interface FormQueryMapper {

    Optional<CurrentFormVersion> findCurrentByFormId(long formId);

    Optional<Long> findFormIdByFormVersionId(long formVersionId);

    List<ApprovalRule> findApprovalRules(
            @Param("formId") long formId,
            @Param("baseDate")LocalDate baseDate
    );

    List<FormSummary> findCurrentForms();

    Optional<FormTemplate> findCurrentTemplate(long formId);
}
