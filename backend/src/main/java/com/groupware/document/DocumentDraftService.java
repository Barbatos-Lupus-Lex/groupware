package com.groupware.document;

import com.groupware.account.AccountQueryMapper;
import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
class DocumentDraftService {

    private final AccountQueryMapper accountQueryMapper;
    private final FormVersionQueryMapper formVersionQueryMapper;
    private final DocumentRepository documentRepository;
    private final Clock clock;

    @Transactional
    public DraftCreatedResponse createDraft(long accountId, CreateDraftRequest request) {
        long drafterEmployeeId = accountQueryMapper.findEmployeeIdByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DRAFTER_NOT_EMPLOYEE));
        CurrentFormVersion formVersion = formVersionQueryMapper.findCurrentByFormId(request.formId())
                .orElseThrow(() -> new BusinessException(ErrorCode.FORM_NOT_AVAILABLE));

        Document document = Document.draft(
                formVersion,
                drafterEmployeeId,
                request.title().strip(),
                request.workingContent().body(),
                request.urgent(),
                LocalDateTime.now(clock)
        );

        Long documentId = documentRepository.save(document);
        return new DraftCreatedResponse(documentId, document.getVersion());
    }
}
