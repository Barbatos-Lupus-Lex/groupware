package com.groupware.form;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FormQueryService {

    private final FormVersionQueryMapper formVersionQueryMapper;

    public Optional<CurrentFormVersion> findCurrentByFormId(long formId) {
        return formVersionQueryMapper.findCurrentByFormId(formId);
    }
}
