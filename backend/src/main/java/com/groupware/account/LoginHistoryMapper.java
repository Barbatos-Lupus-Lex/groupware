package com.groupware.account;

import org.apache.ibatis.annotations.Mapper;

@Mapper
interface LoginHistoryMapper {

    int insert(LoginHistory loginHistory);
}
