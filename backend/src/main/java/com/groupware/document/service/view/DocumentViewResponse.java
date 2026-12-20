package com.groupware.document.service.view;

import com.groupware.common.ErrorCode;
import com.groupware.document.domain.code.AccessBasisType;
import com.groupware.document.domain.ApprovalAvailability;
import com.groupware.document.domain.code.ApprovalLineStatus;
import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.code.DocumentStatus;
import com.groupware.document.domain.DocumentViewer;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record DocumentViewResponse(
        long documentId,
        String documentNo,
        String title,
        DocumentStatus documentStatus,
        String formName,
        boolean urgent,
        Integer submissionRound,
        LocalDateTime lastSubmittedAt,
        LocalDateTime completedAt,
        String body,
        Drafter drafter,
        List<Round> rounds,
        Viewer viewer
) {

    static final String APPROVER_PROXY_OVERLAP_NOTICE =
            "이 결재의 대결 배정이 겹쳐 있어 대결자가 처리할 수 없습니다. 관리자에게 알려 주세요.";

    static DocumentViewResponse of(DocumentViewHeader header, List<DocumentViewApprovalLine> lines,
                                   DocumentViewer viewer) {
        return new DocumentViewResponse(
                header.documentId(),
                header.documentNo(),
                header.title(),
                header.documentStatus(),
                header.formName(),
                header.urgent(),
                header.submissionRound(),
                header.lastSubmittedAt(),
                header.completedAt(),
                header.body(),
                new Drafter(header.drafterName(), header.drafterDepartmentName(), header.drafterGradeName(),
                        header.drafterDutyName()),
                roundsOf(lines),
                new Viewer(viewer.accessBasis(), viewer.availability(), viewer.withdrawable(), viewer.editable(),
                        noticeOf(viewer.availability())));
    }

    private static List<Round> roundsOf(List<DocumentViewApprovalLine> lines) {
        Map<Integer, List<Line>> linesByRound = lines.stream()
                .collect(Collectors.groupingBy(
                        line -> line.submissionRound(),
                        () -> new LinkedHashMap<Integer, List<Line>>(),
                        Collectors.mapping(line -> lineOf(line), Collectors.toList())));
        return linesByRound.entrySet().stream()
                .map(entry -> new Round(entry.getKey(), entry.getValue()))
                .toList();
    }

    private static Line lineOf(DocumentViewApprovalLine line) {
        return new Line(line.step(), line.stepDepartmentName(), line.stepDutyName(), line.approvalLineStatus(),
                line.approverName(), line.approvalProcessType(), signerOf(line), line.processedAt(),
                line.opinion());
    }

    private static Signer signerOf(DocumentViewApprovalLine line) {
        if (line.signerName() == null) {
            return null;
        }
        return new Signer(line.signerName(), line.signerDepartmentName(), line.signerGradeName(),
                line.signerDutyName());
    }

    private static String noticeOf(ApprovalAvailability availability) {
        return switch (availability) {
            case SELF_WITH_PROXY_OVERLAP -> APPROVER_PROXY_OVERLAP_NOTICE;
            case PROXY_OVERLAPPED -> ErrorCode.PROXY_ASSIGNMENT_OVERLAPPED.getMessage();
            case SELF, PROXY, NONE -> null;
        };
    }

    public record Drafter(String name, String departmentName, String gradeName, String dutyName) {
    }

    public record Round(int submissionRound, List<Line> lines) {
    }

    public record Line(
            int step,
            String stepDepartmentName,
            String stepDutyName,
            ApprovalLineStatus approvalLineStatus,
            String approverName,
            ApprovalProcessType approvalProcessType,
            Signer signer,
            LocalDateTime processedAt,
            String opinion
    ) {
    }

    public record Signer(String name, String departmentName, String gradeName, String dutyName) {
    }

    public record Viewer(AccessBasisType accessBasis, ApprovalAvailability availability, boolean withdrawable,
                         boolean editable, String notice) {
    }
}
