package com.groupware.document.persistence;

import com.groupware.document.domain.ApprovalLineStep;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Objects;

@Getter
class ApprovalLineArrivedUpdate {

    private final long documentId;
    private final int submissionRound;
    private final int step;
    private final LocalDateTime arrivedAt;

    private LocalDateTime updatedAt;
    private Long updatedBy;

    ApprovalLineArrivedUpdate(long documentId, int submissionRound, ApprovalLineStep arrivedStep) {
        this.documentId = documentId;
        this.submissionRound = submissionRound;
        this.step = arrivedStep.getStep();
        this.arrivedAt = Objects.requireNonNull(arrivedStep.getArrivedAt(), "arrivedAt");
    }
}
