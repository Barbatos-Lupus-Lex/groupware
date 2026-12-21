package com.groupware.account.service;

import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import com.groupware.organization.OrganizationQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LoggedInUserService {

    private final LoggedInUserQueryMapper loggedInUserQueryMapper;
    private final OrganizationQueryService organizationQueryService;
    private final Clock clock;

    public LoggedInUserResponse getLoggedInUser(long accountId) {
        LoggedInAccountRow account = loggedInUserQueryMapper.findByAccountId(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        LocalDate today = LocalDate.now(clock);
        LoggedInUserResponse.Employee employee = Optional.ofNullable(account.employeeId())
                .flatMap(employeeId -> organizationQueryService.findAffiliation(employeeId, today))
                .map(affiliation -> new LoggedInUserResponse.Employee(
                        affiliation.employeeName(), affiliation.departmentName()))
                .orElse(null);
        return new LoggedInUserResponse(account.loginId(), employee);
    }
}
