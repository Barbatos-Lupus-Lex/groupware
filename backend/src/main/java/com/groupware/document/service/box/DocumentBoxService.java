package com.groupware.document.service.box;

import com.groupware.account.AccountQueryService;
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

    private final AccountQueryService accountQueryService;
    private final DocumentBoxQueryMapper documentBoxQueryMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public DocumentPage<PendingApprovalItem> pendingApprovals(long accountId, PageQuery pageQuery) {
        Optional<Long> employeeId = accountQueryService.findEmployeeIdByAccountId(accountId);
        if (employeeId.isEmpty()) {
            return emptyPage(pageQuery);
        }
        LocalDateTime baseTime = LocalDateTime.now(clock);
        LocalDate today = baseTime.toLocalDate();
        List<PendingApprovalItem> items = documentBoxQueryMapper
                .findPendingApprovals(employeeId.get(), baseTime, pageQuery.size(), pageQuery.offset())
                .stream()
                .map(row -> PendingApprovalItem.of(row, today))
                .toList();
        long totalCount = documentBoxQueryMapper.countPendingApprovals(employeeId.get(), baseTime);
        return new DocumentPage<>(items, pageQuery.page(), pageQuery.size(), totalCount);
    }

    @Transactional(readOnly = true)
    public DocumentPage<MyDocumentItem> myDocuments(long accountId, PageQuery pageQuery) {
        Optional<Long> employeeId = accountQueryService.findEmployeeIdByAccountId(accountId);
        if (employeeId.isEmpty()) {
            return emptyPage(pageQuery);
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

    private <T> DocumentPage<T> emptyPage(PageQuery pageQuery) {
        return new DocumentPage<>(List.of(), pageQuery.page(), pageQuery.size(), 0);
    }
}
