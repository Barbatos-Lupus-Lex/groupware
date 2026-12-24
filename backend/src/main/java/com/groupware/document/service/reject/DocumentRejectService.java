package com.groupware.document.service.reject;

import com.groupware.account.AccountQueryService;
import com.groupware.account.AuthenticatedAccount;
import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.process.ApprovalProcess;
import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.value.ApproverSignature;
import com.groupware.document.domain.Document;
import com.groupware.document.domain.process.RejectionResult;
import com.groupware.document.persistence.DocumentRepository;
import com.groupware.organization.EmployeeAffiliation;
import com.groupware.organization.OrganizationQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentRejectService {

    private final AccountQueryService accountQueryService;
    private final OrganizationQueryService organizationQueryService;
    private final DocumentRepository documentRepository;
    private final Clock clock;

    @Transactional
    public DocumentRejectedResponse reject(AuthenticatedAccount authenticatedAccount, long documentId,
                                           RejectDocumentRequest request) {
        LocalDateTime rejectedAt = LocalDateTime.now(clock);
        Document document = getDocument(documentId);
        long employeeId = findApproverEmployeeId(authenticatedAccount.accountId());
        List<Long> proxyEmployeeIds = findProxyEmployeeIds(document, rejectedAt);
        ApprovalProcessType processType = document.checkApprovableBy(employeeId, request.submissionRound(),
                proxyEmployeeIds);

        ApproverSignature signature = findSignature(employeeId, rejectedAt.toLocalDate());
        ApprovalProcess process = new ApprovalProcess(employeeId, processType, rejectedAt, request.opinion(),
                signature);
        RejectionResult result = document.reject(process, authenticatedAccount.loginHistoryId());
        documentRepository.saveRejection(document, result);
        return new DocumentRejectedResponse(document.getDocumentId(), document.getStatus(),
                document.getSubmissionRound());
    }

    private Document getDocument(long documentId) {
        return documentRepository.findWithCurrentRoundForUpdate(documentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));
    }

    private long findApproverEmployeeId(long accountId) {
        return accountQueryService.findEmployeeIdByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.APPROVER_NOT_EMPLOYEE));
    }

    private List<Long> findProxyEmployeeIds(Document document, LocalDateTime rejectedAt) {
        return document.currentApproverEmployeeId()
                .map(approverEmployeeId -> organizationQueryService.findProxyEmployeeIds(approverEmployeeId,
                        rejectedAt))
                .orElse(List.of());
    }

    private ApproverSignature findSignature(long employeeId, LocalDate baseDate) {
        EmployeeAffiliation affiliation = organizationQueryService.findAffiliation(employeeId, baseDate)
                .orElseThrow(() -> new BusinessException(ErrorCode.APPROVER_NOT_AFFILIATED));
        return new ApproverSignature(affiliation.employeeName(), affiliation.departmentName(),
                affiliation.gradeName(), affiliation.dutyTitle());
    }
}
