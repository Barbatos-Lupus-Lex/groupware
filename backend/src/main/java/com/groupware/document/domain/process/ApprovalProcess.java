package com.groupware.document.domain.process;

import com.groupware.document.domain.code.ApprovalProcessType;
import com.groupware.document.domain.value.ApproverSignature;

import java.time.LocalDateTime;
import java.util.Objects;

public record ApprovalProcess(
        long actualApproverEmployeeId,
        ApprovalProcessType processType,
        LocalDateTime processedAt,
        String opinion,
        ApproverSignature signature
) {
    private static final int OPINION_MAX_LENGTH = 1000;

    public ApprovalProcess {
        Objects.requireNonNull(processType, "processType");
        Objects.requireNonNull(processedAt, "processedAt");
        Objects.requireNonNull(signature, "signature");

        if (opinion != null && opinion.isBlank()) {
            throw new IllegalArgumentException("결재 의견이 비어 있습니다. 의견이 없으면 null이어야 합니다.");
        }
        if (opinion != null && opinion.length() > OPINION_MAX_LENGTH) {
            throw new IllegalArgumentException("결재 의견은 1000자를 넘을 수 없습니다.");
        }
    }
}
