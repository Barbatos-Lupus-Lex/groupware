package com.groupware.account.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.account.service.LoggedInUserResponse;
import com.groupware.account.service.LoggedInUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class LoggedInUserController {

    private final LoggedInUserService loggedInUserService;

    @GetMapping("/api/me")
    public LoggedInUserResponse loggedInUser(@AuthenticationPrincipal AuthenticatedAccount authenticatedAccount) {
        return loggedInUserService.getLoggedInUser(authenticatedAccount.accountId());
    }
}
