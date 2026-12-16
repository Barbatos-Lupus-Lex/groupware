package com.groupware.organization;

//조직에서 맡은 직책을 나타내는 enum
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
