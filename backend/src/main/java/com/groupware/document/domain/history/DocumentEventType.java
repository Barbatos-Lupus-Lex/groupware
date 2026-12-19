package com.groupware.document.domain.history;

public enum DocumentEventType {

    SUBMITTED,
    APPROVED,
    FINAL_APPROVED,
    REJECTED,
    WITHDRAWN,
    RESUBMITTED;

    boolean isApproverAction() { //결재자가 한일인가?
        return switch (this) {
            case APPROVED, FINAL_APPROVED, REJECTED -> true;
            case SUBMITTED, WITHDRAWN, RESUBMITTED -> false;
        };
    }

    public boolean carriesContentHash() {
        return switch (this) {
            case SUBMITTED, RESUBMITTED, FINAL_APPROVED -> true;
            case APPROVED, REJECTED, WITHDRAWN -> false;
        };
    }
}
