package com.groupware.form.web;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.form.FormQueryService;
import com.groupware.form.FormSummary;
import com.groupware.form.FormTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
class FormController {

    private final FormQueryService formQueryService;

    @GetMapping("/api/forms")
    List<FormSummary> forms() {
        return formQueryService.findCurrentForms();
    }

    @GetMapping("/api/forms/{formId}")
    FormTemplate form(@PathVariable long formId) {
        return formQueryService.findCurrentTemplate(formId)
                .orElseThrow(() -> new BusinessException(ErrorCode.FORM_NOT_AVAILABLE));
    }
}
