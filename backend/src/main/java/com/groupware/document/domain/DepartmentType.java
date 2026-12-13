package com.groupware.document.domain;

public enum DepartmentType {
    TEAM(1, "팀장", "부팀장"),
    OFFICE(2, "실장", "부실장"),
    DIVISION(3, "본부장", "부본부장"),
    COMPANY(4, "대표이사", "부대표");

    private final int level;
    private final String headTitle;
    private final String deputyHeadTitle;

    DepartmentType(int level, String headTitle, String deputyHeadTitle) {
        this.level = level;
        this.headTitle = headTitle;
        this.deputyHeadTitle = deputyHeadTitle;
    }

    public boolean isAtLeast(DepartmentType other) {
        return level >= other.level;
    }

    public String titleOf(DutyType dutyType) {
        return switch (dutyType) {
            case HEAD -> headTitle;
            case DEPUTY_HEAD -> deputyHeadTitle;
            case DOCUMENT_HANDLER -> throw new IllegalArgumentException("문서담당은 결재 자리의 직책이 아닙니다.");
        };
    }
}

