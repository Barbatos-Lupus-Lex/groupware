package com.groupware.document.service.approve;

import com.groupware.account.AccountQueryService;
import com.groupware.account.AuthenticatedAccount;
import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.*;
import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.process.ApprovalOutcome;
import com.groupware.document.domain.process.ApprovalProcess;
import com.groupware.document.domain.process.ApprovalResult;
import com.groupware.document.domain.process.FinalApproval;
import com.groupware.document.domain.value.ApproverSignature;
import com.groupware.document.domain.value.DocumentNumber;
import com.groupware.document.persistence.DocumentRepository;
import com.groupware.numbering.NumberingKey;
import com.groupware.numbering.NumberingService;
import com.groupware.numbering.NumberingType;
import com.groupware.organization.EmployeeAffiliation;
import com.groupware.organization.OrganizationQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

@Service
public class DocumentApproveService {

    private final AccountQueryService accountQueryService;
    private final OrganizationQueryService organizationQueryService;
    private final DocumentRepository documentRepository;
    private final NumberingService numberingService;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public DocumentApproveService(AccountQueryService accountQueryService,
                                  OrganizationQueryService organizationQueryService,
                                  DocumentRepository documentRepository,
                                  NumberingService numberingService,
                                  Clock clock,
                                  PlatformTransactionManager transactionManager) {
        this.accountQueryService = accountQueryService;
        this.organizationQueryService = organizationQueryService;
        this.documentRepository = documentRepository;
        this.numberingService = numberingService;
        this.clock = clock;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public DocumentApprovedResponse approve(AuthenticatedAccount authenticatedAccount, long documentId,
                                            ApproveDocumentRequest request) {
        LocalDateTime approvedAt = LocalDateTime.now(clock);
        Optional<Long> preparedDepartmentId = prepareNumbering(documentId, approvedAt.getYear());

        return transactionTemplate.execute(status -> approveInTransaction(authenticatedAccount, documentId, request,
                approvedAt, preparedDepartmentId));
    }

    private Optional<Long> prepareNumbering(long documentId, int year) {
        Optional<Long> managingDepartmentId = documentRepository.findManagingDepartmentId(documentId);
        managingDepartmentId.ifPresent(departmentId -> numberingService.prepare(registrationKey(departmentId, year)));
        return managingDepartmentId;
    }

    private DocumentApprovedResponse approveInTransaction(AuthenticatedAccount authenticatedAccount, long documentId,
                                                          ApproveDocumentRequest request, LocalDateTime approvedAt,
                                                          Optional<Long> preparedDepartmentId) {
        Document document = getDocument(documentId);
        long employeeId = findApproverEmployeeId(authenticatedAccount.accountId());
        List<Long> proxyEmployeeIds = findProxyEmployeeIds(document, approvedAt);
        ApprovalProcessType processType = document.checkApprovableBy(employeeId, request.submissionRound(),
                proxyEmployeeIds);

        ApproverSignature signature = findSignature(employeeId, approvedAt.toLocalDate());
        ApprovalProcess process = new ApprovalProcess(employeeId, processType, approvedAt, request.opinion(),
                signature);
        ApprovalOutcome outcome = document.approve(process, authenticatedAccount.loginHistoryId());
        String documentNo = switch (outcome) {
            case ApprovalResult result -> {
                documentRepository.saveApproval(document, result);
                yield null;
            }
            case FinalApproval finalApproval -> complete(document, finalApproval, approvedAt, preparedDepartmentId);
        };
        return new DocumentApprovedResponse(document.getDocumentId(), document.getStatus(),
                document.getSubmissionRound(), documentNo);
    }

    private String complete(Document document, FinalApproval finalApproval, LocalDateTime approvedAt,
                            Optional<Long> preparedDepartmentId) {
        documentRepository.saveApprovedStep(document, finalApproval.approvedStep());
        long managingDepartmentId = document.getManagingDepartmentId();
        int year = approvedAt.getYear();
        int sequence = takeNextNumber(managingDepartmentId, year, preparedDepartmentId);
        String departmentName = findDepartmentName(managingDepartmentId, approvedAt.toLocalDate());
        DocumentNumber documentNumber = new DocumentNumber(departmentName, year, sequence);
        document.complete(finalApproval, documentNumber);
        documentRepository.saveCompletion(document, finalApproval);
        return documentNumber.value();
    }

    private int takeNextNumber(long managingDepartmentId, int year, Optional<Long> preparedDepartmentId) {
        OptionalInt sequence = numberingService.takeNext(registrationKey(managingDepartmentId, year));
        if (sequence.isPresent()) {
            return sequence.getAsInt();
        }
        boolean changedAfterPreparation = !preparedDepartmentId.equals(Optional.of(managingDepartmentId));
        if (changedAfterPreparation) {
            throw new BusinessException(ErrorCode.DOCUMENT_MANAGING_DEPARTMENT_CHANGED,
                    "준비한 관리 부서 id = %s, 잠가 읽은 관리 부서 id = %d, 연도 = %d".formatted(
                            preparedDepartmentId.map(departmentId -> String.valueOf(departmentId)).orElse("없음"),
                            managingDepartmentId, year));
        }
        throw new IllegalStateException("준비한 관리 부서의 채번 레코드를 찾을 수 없습니다. 관리 부서 id = %d, 연도 = %d"
                .formatted(managingDepartmentId, year));
    }

    private String findDepartmentName(long managingDepartmentId, LocalDate baseDate) {
        return organizationQueryService.findDepartmentName(managingDepartmentId, baseDate)
                .orElseThrow(() -> new IllegalStateException("완료 날짜에 관리 부서의 이름을 찾을 수 없습니다. 관리 부서 id = %d, 날짜 = %s"
                        .formatted(managingDepartmentId, baseDate)));
    }

    private NumberingKey registrationKey(long managingDepartmentId, int year) {
        return new NumberingKey(NumberingType.DOCUMENT_REGISTRATION, managingDepartmentId, year);
    }

    private Document getDocument(long documentId) {
        return documentRepository.findWithCurrentRoundForUpdate(documentId)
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
