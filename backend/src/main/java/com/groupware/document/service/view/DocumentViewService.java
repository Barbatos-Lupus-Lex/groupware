package com.groupware.document.service.view;

import com.groupware.account.AccountQueryService;
import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.Document;
import com.groupware.document.domain.DocumentViewer;
import com.groupware.document.persistence.DocumentRepository;
import com.groupware.organization.OrganizationQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DocumentViewService {

    private final AccountQueryService accountQueryService;
    private final OrganizationQueryService organizationQueryService;
    private final DocumentRepository documentRepository;
    private final DocumentViewQueryMapper documentViewQueryMapper;
    private final Clock clock;

    @Transactional
    public DocumentViewResponse view(long accountId, long documentId) {
        LocalDateTime viewedAt = LocalDateTime.now(clock);
        Document document = getDocument(documentId); //이번 회차에대한 결재선에 대한 정보를 문서객체로 가지고 있음
        long employeeId = findViewerEmployeeId(accountId);
        List<Long> proxyEmployeeIds = findProxyEmployeeIds(document, viewedAt);
        DocumentViewer viewer = document.checkViewableBy(employeeId, proxyEmployeeIds);

        Optional<LocalDateTime> lastViewedAt = documentRepository.findLastViewedAt(documentId,
                document.getSubmissionRound(), accountId);
        document.recordView(viewer, lastViewedAt, viewedAt)
                .ifPresent(viewLog -> documentRepository.saveViewLog(document, viewLog));

        DocumentViewHeader header = documentViewQueryMapper.findHeader(documentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));
        List<DocumentViewApprovalLine> lines = documentViewQueryMapper.findApprovalLines(documentId);
        return DocumentViewResponse.of(header, lines, viewer);
    }

    private Document getDocument(long documentId) {
        return documentRepository.findWithCurrentRound(documentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));
    }

    private long findViewerEmployeeId(long accountId) {
        return accountQueryService.findEmployeeIdByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));
    }

    private List<Long> findProxyEmployeeIds(Document document, LocalDateTime viewedAt) {
        return document.currentApproverEmployeeId()
                .map(approverEmployeeId -> organizationQueryService.findProxyEmployeeIds(approverEmployeeId,
                        viewedAt))
                .orElse(List.of());
    }
}
