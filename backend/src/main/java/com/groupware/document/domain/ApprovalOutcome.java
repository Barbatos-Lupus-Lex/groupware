package com.groupware.document.domain;

public sealed interface ApprovalOutcome permits ApprovalResult, FinalApproval {

    ApprovalLineStep approvedStep();

    ApprovalHistory history();
}
