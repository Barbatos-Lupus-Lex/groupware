package com.groupware.document.service;

import com.groupware.account.AccountQueryService;
import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.ApprovalOutcome;
import com.groupware.document.domain.ApprovalProcess;
import com.groupware.document.domain.ApprovalProcessType;
import com.groupware.document.domain.ApprovalResult;
import com.groupware.document.domain.ApproverSignature;
import com.groupware.document.domain.Document;
import com.groupware.document.domain.FinalApproval;
import com.groupware.document.persistence.DocumentRepository;
import com.groupware.organization.EmployeeAffiliation;
import com.groupware.organization.OrganizationQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DocumentApproveService {

    private final AccountQueryService accountQueryService;
    private final OrganizationQueryService organizationQueryService;
    private final DocumentRepository documentRepository;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public DocumentApproveService(AccountQueryService accountQueryService,
                                  OrganizationQueryService organizationQueryService,
                                  DocumentRepository documentRepository,
                                  Clock clock,
                                  PlatformTransactionManager transactionManager) {
        this.accountQueryService = accountQueryService;
        this.organizationQueryService = organizationQueryService;
        this.documentRepository = documentRepository;
        this.clock = clock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public DocumentApprovedResponse approve(ApproveDocumentCommand command) {
        LocalDateTime approvedAt = LocalDateTime.now(clock);

        return transactionTemplate.execute(status -> approveInTransaction(command, approvedAt));
    }

    private DocumentApprovedResponse approveInTransaction(ApproveDocumentCommand command, LocalDateTime approvedAt) {
        Document document = getDocument(command.documentId());
        long employeeId = findApproverEmployeeId(command.accountId());
        List<Long> proxyEmployeeIds = findProxyEmployeeIds(document, approvedAt);
        ApprovalProcessType processType = document.checkApprovableBy(employeeId, command.submissionRound(),
                proxyEmployeeIds);

        ApproverSignature signature = findSignature(employeeId, approvedAt.toLocalDate());
        ApprovalProcess process = new ApprovalProcess(employeeId, processType, approvedAt, command.opinion(),
                signature);
        ApprovalOutcome outcome = document.approve(process, command.loginHistoryId());
        switch (outcome) {
            case ApprovalResult result -> documentRepository.saveApproval(document, result);
            case FinalApproval finalApproval ->
                    throw new IllegalStateException("마지막 결재 칸의 승인은 아직 만들지 않았습니다.");
        }
        return new DocumentApprovedResponse(document.getDocumentId(), document.getStatus(),
                document.getSubmissionRound());
    }

    private Document getDocument(long documentId) {
        return documentRepository.findForApproval(documentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));
    }

    private long findApproverEmployeeId(long accountId) {
        return accountQueryService.findEmployeeIdByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.APPROVER_NOT_EMPLOYEE));
    }

    private List<Long> findProxyEmployeeIds(Document document, LocalDateTime approvedAt) {
        return document.currentApproverEmployeeId()
                .map(approverEmployeeId -> organizationQueryService.findProxyEmployeeIds(approverEmployeeId,
                        approvedAt))
                .orElse(List.of());
    }

    private ApproverSignature findSignature(long employeeId, LocalDate baseDate) {
        EmployeeAffiliation affiliation = organizationQueryService.findAffiliation(employeeId, baseDate)
                .orElseThrow(() -> new BusinessException(ErrorCode.APPROVER_NOT_AFFILIATED));
        return new ApproverSignature(affiliation.employeeName(), affiliation.departmentName(),
                affiliation.gradeName(), affiliation.dutyTitle());
    }
}
