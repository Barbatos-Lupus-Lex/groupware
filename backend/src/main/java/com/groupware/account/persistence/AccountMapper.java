package com.groupware.account.persistence;

import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

@Mapper
interface AccountMapper {
    Optional<AccountRow> findByLoginId(String loginId);
}
