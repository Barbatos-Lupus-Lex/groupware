package com.groupware.account;

import com.groupware.account.service.LogoutHistoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

class LogoutHistoryHandlerTest {

    @Test
    @DisplayName("LOGOUT 기록이 실패해도 예외를 밖으로 던지지 않아 로그아웃은 끝난다.")
    void recordFailureDoesNotStopLogout() {
        LogoutHistoryService failingService = mock(LogoutHistoryService.class);
        doThrow(new RuntimeException("DB 끊김"))
                .when(failingService).record(any(AuthenticatedAccount.class), anyString());
        LogoutHistoryHandler handler = new LogoutHistoryHandler(failingService);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("192.0.2.23");
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(new AuthenticatedAccount((1L), 1L), null, List.of());

        assertThatCode(() -> handler.logout(request, new MockHttpServletResponse(), authentication)).doesNotThrowAnyException();

    }
}
