package com.groupware.document.persistence;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
interface ApprovalLineMapper {
    int insert(ApprovalLineInsert approvalLineInsert);

    List<ApprovalLineRow> findByRound(
            @Param("documentId") long documentId,
            @Param("submissionRound") int submissionRound
    );

    int updateApproved(ApprovalLineApprovedUpdate approvalLineApprovedUpdate);

    int updateArrived(ApprovalLineArrivedUpdate approvalLineArrivedUpdate);
}
