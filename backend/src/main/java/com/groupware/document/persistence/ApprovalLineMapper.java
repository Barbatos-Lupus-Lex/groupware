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

    int updateApproved(ApprovalLineProcessedUpdate approvalLineProcessedUpdate);

    int updateArrived(ApprovalLineArrivedUpdate approvalLineArrivedUpdate);

    int updateRejected(ApprovalLineProcessedUpdate approvalLineProcessedUpdate);

    int updateStopped(ApprovalLineStoppedUpdate approvalLineStoppedUpdate);

    int updateStoppedForWithdrawal(ApprovalLineStoppedUpdate approvalLineStoppedUpdate);
}
