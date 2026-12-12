package com.groupware.account.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.account.service.LoginRequest;
import com.groupware.account.service.LoginResult;
import com.groupware.account.service.LoginService;
import com.groupware.common.BusinessException;
import com.groupware.common.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class LoginController {

    private final LoginService loginService;
    private final LoginSessionIssuer loginSessionIssuer;

    @PostMapping("/api/auth/login")
    public ResponseEntity<Void> login(@Valid @RequestBody LoginRequest loginRequest, HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) {
        String ipAddress = httpServletRequest.getRemoteAddr();
        LoginResult loginResult = loginService.login(loginRequest.loginId(), loginRequest.password(), ipAddress);
        if (!loginResult.isSuccess()) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        AuthenticatedAccount authenticatedAccount =
                new AuthenticatedAccount(loginResult.accountId(), loginResult.loginHistoryId());
        loginSessionIssuer.issue(authenticatedAccount, httpServletRequest, httpServletResponse);
        return ResponseEntity.noContent().build();
    }


}
