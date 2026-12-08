package com.groupware.common;

import java.time.LocalDateTime;

/**
 * 인터셉터 테스트 전용 쓰기 객체
 */
public class GradeRow {

    Long gradeId;
    String gradeName;
    Integer displayOrder;
    String active;
    LocalDateTime createdAt;
    Long createdBy;
    LocalDateTime updatedAt;
    Long updatedBy;

    static GradeRow active(String gradeName) {
        GradeRow row = new GradeRow();
        row.gradeName = gradeName;
        row.displayOrder = 999;
        row.active = "Y";
        return row;
    }
}
