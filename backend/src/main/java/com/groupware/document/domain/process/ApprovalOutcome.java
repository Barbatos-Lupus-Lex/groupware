package com.groupware.document.domain.process;

import com.groupware.document.domain.history.ApprovalHistory;
import com.groupware.document.domain.ApprovalLineStep;

public sealed interface ApprovalOutcome permits ApprovalResult, FinalApproval {

    ApprovalLineStep approvedStep();

    ApprovalHistory history();
}
