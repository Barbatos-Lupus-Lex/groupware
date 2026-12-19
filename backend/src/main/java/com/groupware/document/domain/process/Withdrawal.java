package com.groupware.document.domain.process;

import java.time.LocalDateTime;
import java.util.Objects;

public record Withdrawal(
        long employeeId,
        int submissionRound,
        String reason,
        LocalDateTime withdrawnAt
) {
    public Withdrawal {
        Objects.requireNonNull(withdrawnAt, "withdrawnAt");
    }
}
