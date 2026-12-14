package com.groupware.organization;

public enum DutyType {
    HEAD,
    DEPUTY_HEAD,
    DOCUMENT_HANDLER;

    public boolean isSeat() {
        return switch (this) {
            case HEAD, DEPUTY_HEAD -> true;
            case DOCUMENT_HANDLER -> false;
        };
    }
}
