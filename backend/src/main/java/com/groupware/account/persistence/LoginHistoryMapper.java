package com.groupware.account.persistence;

import com.groupware.account.domain.LoginHistory;
import org.apache.ibatis.annotations.Mapper;

@Mapper
interface LoginHistoryMapper {

    int insert(LoginHistory loginHistory);
}
