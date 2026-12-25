package com.groupware.document.service.box;

import com.groupware.document.domain.code.DocumentStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
interface DocumentBoxQueryMapper {

    List<PendingApprovalRow> findPendingApprovals(@Param("employeeId") long employeeId,
                                                  @Param("accountId") long accountId,
                                                  @Param("baseTime") LocalDateTime baseTime,
                                                  @Param("limit") int limit,
                                                  @Param("offset") int offset);

    long countPendingApprovals(@Param("employeeId") long employeeId,
                               @Param("baseTime") LocalDateTime baseTime);

    long countUnviewedPendingApprovals(@Param("employeeId") long employeeId,
                                       @Param("accountId") long accountId,
                                       @Param("baseTime") LocalDateTime baseTime);

    List<MyDocumentRow> findMyDocuments(@Param("employeeId") long employeeId,
                                        @Param("limit") int limit,
                                        @Param("offset") int offset);

    long countMyDocuments(@Param("employeeId") long employeeId);

    List<MyDocumentRow> findRecentMyDocuments(@Param("employeeId") long employeeId,
                                              @Param("documentStatus") DocumentStatus documentStatus,
                                              @Param("limit") int limit);

    MyDocumentCounts countMyDocumentsByStatus(@Param("employeeId") long employeeId);
}
