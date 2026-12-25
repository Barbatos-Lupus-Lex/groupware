package com.groupware.document.service.box;

import com.groupware.account.AccountQueryService;
import com.groupware.document.domain.code.DocumentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DocumentBoxService {

    private static final int RECENT_DOCUMENT_LIMIT = 3;

    private final AccountQueryService accountQueryService;
    private final DocumentBoxQueryMapper documentBoxQueryMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PendingApprovalPage pendingApprovals(long accountId, PageQuery pageQuery) {
        Optional<Long> employeeId = accountQueryService.findEmployeeIdByAccountId(accountId);
        if (employeeId.isEmpty()) {
            return new PendingApprovalPage(List.of(), pageQuery.page(), pageQuery.size(), 0, 0);
        }
        LocalDateTime baseTime = LocalDateTime.now(clock);
        LocalDate today = baseTime.toLocalDate();
        List<PendingApprovalItem> items = documentBoxQueryMapper
                .findPendingApprovals(employeeId.get(), accountId, baseTime, pageQuery.size(), pageQuery.offset())
                .stream()
                .map(row -> PendingApprovalItem.of(row, today))
                .toList();
        long totalCount = documentBoxQueryMapper.countPendingApprovals(employeeId.get(), baseTime);
        long unviewedCount = documentBoxQueryMapper.countUnviewedPendingApprovals(employeeId.get(), accountId,
                baseTime);
        return new PendingApprovalPage(items, pageQuery.page(), pageQuery.size(), totalCount, unviewedCount);
    }

    @Transactional(readOnly = true)
    public DocumentPage<MyDocumentItem> myDocuments(long accountId, PageQuery pageQuery) {
        Optional<Long> employeeId = accountQueryService.findEmployeeIdByAccountId(accountId);
        if (employeeId.isEmpty()) {
            return new DocumentPage<>(List.of(), pageQuery.page(), pageQuery.size(), 0);
        }
        LocalDate today = LocalDate.now(clock);
        List<MyDocumentItem> items = documentBoxQueryMapper
                .findMyDocuments(employeeId.get(), pageQuery.size(), pageQuery.offset())
                .stream()
                .map(row -> MyDocumentItem.of(row, today))
                .toList();
        long totalCount = documentBoxQueryMapper.countMyDocuments(employeeId.get());
        return new DocumentPage<>(items, pageQuery.page(), pageQuery.size(), totalCount);
    }

    @Transactional(readOnly = true)
    public MyDocumentSummary myDocumentSummary(long accountId) {
        Optional<Long> employeeId = accountQueryService.findEmployeeIdByAccountId(accountId);
        if (employeeId.isEmpty()) {
            return MyDocumentSummary.empty();
        }
        LocalDate today = LocalDate.now(clock);
        MyDocumentCounts counts = documentBoxQueryMapper.countMyDocumentsByStatus(employeeId.get());
        return new MyDocumentSummary(
                counts,
                findRecentItems(employeeId.get(), DocumentStatus.IN_PROGRESS, today),
                findRecentItems(employeeId.get(), DocumentStatus.COMPLETED, today),
                findRecentItems(employeeId.get(), DocumentStatus.REJECTED, today),
                findRecentItems(employeeId.get(), DocumentStatus.DRAFT, today));
    }

    private List<MyDocumentItem> findRecentItems(long employeeId, DocumentStatus documentStatus, LocalDate today) {
        return documentBoxQueryMapper.findRecentMyDocuments(employeeId, documentStatus, RECENT_DOCUMENT_LIMIT)
                .stream()
                .map(row -> MyDocumentItem.of(row, today))
                .toList();
    }
}
