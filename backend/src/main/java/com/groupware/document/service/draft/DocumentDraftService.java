package com.groupware.document.service.draft;

import com.groupware.account.AccountQueryService;
import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.Document;
import com.groupware.document.persistence.DocumentRepository;
import com.groupware.form.CurrentFormVersion;
import com.groupware.form.FormQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DocumentDraftService {

    private final AccountQueryService accountQueryService;
    private final FormQueryService formQueryService;
    private final DocumentRepository documentRepository;
    private final DraftQueryMapper draftQueryMapper;
    private final Clock clock;

    @Transactional
    public DraftCreatedResponse createDraft(long accountId, CreateDraftRequest request) {
        long drafterEmployeeId = findDrafterEmployeeId(accountId);
        CurrentFormVersion formVersion = formQueryService.findCurrentByFormId(request.formId())
                .orElseThrow(() -> new BusinessException(ErrorCode.FORM_NOT_AVAILABLE));

        Document document = Document.draft(
                formVersion,
                drafterEmployeeId,
                request.title(),
                request.workingContent().body(),
                request.urgent(),
                LocalDateTime.now(clock)
        );

        Long documentId = documentRepository.save(document);
        return new DraftCreatedResponse(documentId, document.getVersion(), document.getWorkingSavedAt());
    }

    @Transactional
    public DraftUpdatedResponse updateDraft(long accountId, long documentId, UpdateDraftRequest request) {
        long drafterEmployeeId = findDrafterEmployeeId(accountId);
        Document document = documentRepository.findByIdAndDrafter(documentId, drafterEmployeeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));

        document.editDraft(
                request.title(),
                request.workingContent().body(),
                request.urgent(),
                request.version(),
                LocalDateTime.now(clock)
        );

        int newVersion = documentRepository.updateDraft(document);
        return new DraftUpdatedResponse(newVersion, document.getWorkingSavedAt());
    }

    @Transactional(readOnly = true)
    public DraftResponse findDraft(long accountId, long documentId) {
        long drafterEmployeeId = findDrafterEmployeeId(accountId);
        return draftQueryMapper.findEditableDraft(documentId, drafterEmployeeId)
                .map(row -> DraftResponse.from(row))
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));
    }

    private long findDrafterEmployeeId(long accountId) {
        return accountQueryService.findEmployeeIdByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DRAFTER_NOT_EMPLOYEE));
    }
}
