package com.groupware.form;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FormQueryService {

    private final FormQueryMapper formQueryMapper;

    public Optional<CurrentFormVersion> findCurrentByFormId(long formId) {
        return formQueryMapper.findCurrentByFormId(formId);
    }

    public Optional<CurrentFormVersion> findCurrentByFormVersionId(long formVersionId) {
        return formQueryMapper.findFormIdByFormVersionId(formVersionId)
                .flatMap(formId -> formQueryMapper.findCurrentByFormId(formId));
    }

    public List<ApprovalRule> findApprovalRules(long formId, LocalDate baseDate) {
        return formQueryMapper.findApprovalRules(formId, baseDate);
    }

    public List<FormSummary> findCurrentForms() {
        return formQueryMapper.findCurrentForms();
    }

    public Optional<FormTemplate> findCurrentTemplate(long formId) {
        return formQueryMapper.findCurrentTemplate(formId);
    }
}
