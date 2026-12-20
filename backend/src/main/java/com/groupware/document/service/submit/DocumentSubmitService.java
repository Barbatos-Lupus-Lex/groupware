package com.groupware.document.service.submit;

import com.groupware.account.AccountQueryService;
import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.document.domain.ApprovalLine;
import com.groupware.document.domain.ApprovalLineDepartments;
import com.groupware.document.domain.ApprovalLineDrafter;
import com.groupware.document.domain.Document;
import com.groupware.document.domain.process.SubmissionResult;
import com.groupware.document.persistence.DocumentRepository;
import com.groupware.form.ApprovalRule;
import com.groupware.form.ApprovalRules;
import com.groupware.form.CurrentFormVersion;
import com.groupware.form.FormQueryService;
import com.groupware.organization.ChainDepartment;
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
public class DocumentSubmitService {

    private final AccountQueryService accountQueryService;
    private final FormQueryService formQueryService;
    private final OrganizationQueryService organizationQueryService;
    private final DocumentRepository documentRepository;
    private final Clock clock;

    @Transactional
    public DocumentSubmittedResponse submit(SubmitDocumentCommand command) {
        LocalDateTime baseTime = LocalDateTime.now(clock);
        LocalDate baseDate = baseTime.toLocalDate();

        Document document = getDocument(command.documentId());
        long drafterEmployeeId = findDrafterEmployeeId(command.accountId());
        document.checkSubmittableBy(drafterEmployeeId, command.version());

        CurrentFormVersion latestFormVersion = findLatestFormVersion(document);
        ApprovalRule approvalRule = findApprovalRule(latestFormVersion, baseDate);
        EmployeeAffiliation drafterAffiliation = findAffiliation(drafterEmployeeId, baseDate);
        ApprovalLine approvalLine = createApprovalLine(drafterAffiliation, approvalRule, baseTime);

        SubmissionResult result = document.submit(latestFormVersion, approvalRule, drafterAffiliation, approvalLine,
                command.loginHistoryId(), baseTime);
        documentRepository.saveSubmission(document, result);
        return new DocumentSubmittedResponse(document.getDocumentId(), document.getStatus(), document.getSubmissionRound());
    }

    @Transactional
    public DocumentSubmittedResponse resubmit(SubmitDocumentCommand command) {
        LocalDateTime baseTime = LocalDateTime.now(clock);
        LocalDate baseDate = baseTime.toLocalDate();

        Document document = getDocument(command.documentId());
        long drafterEmployeeId = findDrafterEmployeeId(command.accountId());
        document.checkResubmittableBy(drafterEmployeeId, command.version());

        CurrentFormVersion latestFormVersion = findLatestFormVersion(document);
        ApprovalRule approvalRule = findApprovalRule(latestFormVersion, baseDate);
        EmployeeAffiliation drafterAffiliation = findAffiliation(drafterEmployeeId, baseDate);
        ApprovalLine approvalLine = createApprovalLine(drafterAffiliation, approvalRule, baseTime);

        SubmissionResult result = document.resubmit(latestFormVersion, approvalRule, drafterAffiliation,
                approvalLine, command.loginHistoryId(), baseTime);
        documentRepository.saveSubmission(document, result);
        return new DocumentSubmittedResponse(document.getDocumentId(), document.getStatus(), document.getSubmissionRound());
    }

    private Document getDocument(long documentId) {
        return documentRepository.findByIdForUpdate(documentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DOCUMENT_NOT_FOUND));
    }

    private long findDrafterEmployeeId(long accountId) {
        return accountQueryService.findEmployeeIdByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.DRAFTER_NOT_EMPLOYEE));
    }

    private CurrentFormVersion findLatestFormVersion(Document document) {
        return formQueryService.findCurrentByFormVersionId(document.getFormVersionId())
                .orElseThrow(() -> new BusinessException(ErrorCode.FORM_NOT_SUBMITTABLE));
    }

    private ApprovalRule findApprovalRule(CurrentFormVersion latestFormVersion, LocalDate baseDate) {
        List<ApprovalRule> rules = formQueryService.findApprovalRules(latestFormVersion.formId(), baseDate);
        return new ApprovalRules(rules).ruleForSubmission();
    }

    private EmployeeAffiliation findAffiliation(long employeeId, LocalDate baseDate) {
        return organizationQueryService.findAffiliation(employeeId, baseDate)
                .orElseThrow(() -> new BusinessException(ErrorCode.APPROVAL_LINE_UNAVAILABLE));
    }

    private ApprovalLine createApprovalLine(EmployeeAffiliation drafterAffiliation, ApprovalRule approvalRule,
                                            LocalDateTime baseTime) {
        LocalDate baseDate = baseTime.toLocalDate();
        List<ChainDepartment> chain = organizationQueryService.findDepartmentChain(drafterAffiliation.departmentId(), baseDate);
        List<Long> departmentIds = chain.stream()
                .map(department -> department.departmentId())
                .toList();
        ApprovalLineDepartments departments = new ApprovalLineDepartments(
                chain,
                organizationQueryService.findSeatHolders(departmentIds, baseDate),
                organizationQueryService.findActingEmployees(departmentIds, baseTime, baseDate));
        ApprovalLineDrafter drafter = new ApprovalLineDrafter(drafterAffiliation.employeeId(), drafterAffiliation.dutyType());
        return departments.createApprovalLine(drafter, approvalRule.finalApprovalDepartmentType());
    }
}
