package com.groupware.account;

import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

@Mapper
public interface AccountQueryMapper {

    Optional<Long> findEmployeeIdByAccountId(long accountId);

}
