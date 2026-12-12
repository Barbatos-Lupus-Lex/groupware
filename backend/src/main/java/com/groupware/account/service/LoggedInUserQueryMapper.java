package com.groupware.account.service;

import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

@Mapper
interface LoggedInUserQueryMapper {

    Optional<LoggedInUserResponse> findByAccountId(Long accountId);
}
