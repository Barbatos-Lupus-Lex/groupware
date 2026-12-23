package com.groupware.document.service.submit;

import com.groupware.document.domain.code.ApproverType;

import java.time.LocalDateTime;
import java.util.List;

public record ApprovalLinePreviewResponse(
        LocalDateTime calculatedAt,
        List<Step> steps
) {

    public record Step(
            int step,
            String stepDepartmentName,
            String stepDutyName,
            String approverName,
            ApproverType approverType
    ) {
    }
}
