package com.groupware.numbering;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
interface NumberingMapper {

    boolean exists(
            @Param("numberingType") NumberingType numberingType,
            @Param("scopeId") long scopeId,
            @Param("periodYear") int periodYear
    );

    int insert(NumberingInsert numbering);

    Optional<Integer> findNextNumberForUpdate(
            @Param("numberingType") NumberingType numberingType,
            @Param("scopeId") long scopeId,
            @Param("periodYear") int periodYear
    );

    int advance(NumberingAdvance numbering);
}
