package com.groupware.document.service.approval;

import com.groupware.account.AccountQueryService;
import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.Document;
import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.process.ApprovalProcess;
import com.groupware.document.domain.value.ApproverSignature;
import com.groupware.organization.EmployeeAffiliation;
import com.groupware.organization.OrganizationQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
class ApprovalProcessFactory {

    private final AccountQueryService accountQueryService;
    private final OrganizationQueryService organizationQueryService;

    ApprovalProcess create(Document document, long accountId, int submissionRound, String opinion,
                           LocalDateTime processedAt) {
        long employeeId = findApproverEmployeeId(accountId);
        List<Long> proxyEmployeeIds = findProxyEmployeeIds(document, processedAt);
        ApprovalProcessType processType = document.checkApprovableBy(employeeId, submissionRound, proxyEmployeeIds);

        ApproverSignature signature = findSignature(employeeId, processedAt.toLocalDate());
        return new ApprovalProcess(employeeId, processType, processedAt, opinion, signature);
    }

    private long findApproverEmployeeId(long accountId) {
        return accountQueryService.findEmployeeIdByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.APPROVER_NOT_EMPLOYEE));
    }

    private List<Long> findProxyEmployeeIds(Document document, LocalDateTime processedAt) {
        return document.currentApproverEmployeeId()
                .map(approverEmployeeId -> organizationQueryService.findProxyEmployeeIds(approverEmployeeId,
                        processedAt))
                .orElse(List.of());
    }

    private ApproverSignature findSignature(long employeeId, LocalDate baseDate) {
        EmployeeAffiliation affiliation = organizationQueryService.findAffiliation(employeeId, baseDate)
                .orElseThrow(() -> new BusinessException(ErrorCode.APPROVER_NOT_AFFILIATED));
        return new ApproverSignature(affiliation.employeeName(), affiliation.departmentName(),
                affiliation.gradeName(), affiliation.dutyTitle());
    }
}
