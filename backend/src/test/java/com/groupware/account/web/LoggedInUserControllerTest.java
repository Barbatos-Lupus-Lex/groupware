package com.groupware.account.web;

import com.groupware.account.AuthenticatedAccount;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.List;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@AutoConfigureMockMvc
class LoggedInUserControllerTest {

    private static final String TEST_LOGIN_ID = "test_login";
    private static final long UNUSED_LOGIN_HISTORY_ID = 1L;

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    LoggedInUserControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    @DisplayName("로그인한 사람이 호출하면 200과 로그인 아이디를 돌려주고, 계정 ID는 내보내지 않는다.")
    void meReturnLoginId() throws Exception{
        long accountId = findAccountId(TEST_LOGIN_ID);
        mockMvc.perform(get("/api/me").with(authentication(loggedIn(accountId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loginId").value(TEST_LOGIN_ID))
                .andExpect(jsonPath("$.accountId").doesNotExist());
    }

    @Test
    @DisplayName("로그인 하지 않으면 401과 UNAUTHORIZED를 돌려준다.")
    void meWithoutLoginReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("세션의 계정이 DB에 없으면 401과  UNAUTHORIZED를 돌려준다.")
    void mWithMissingAccountReturnsUnauthorized() throws Exception {
        long missingAccountId = Long.MAX_VALUE;
        mockMvc.perform(get("/api/me").with(authentication(loggedIn(missingAccountId))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    private Authentication loggedIn(long accountId) {
        AuthenticatedAccount authenticatedAccount = new AuthenticatedAccount(accountId, UNUSED_LOGIN_HISTORY_ID);
        return UsernamePasswordAuthenticationToken.authenticated(authenticatedAccount, null, List.of());
    }

    private long findAccountId(String loginId) {
        return jdbcTemplate.queryForObject(
                "SELECT account_id FROM account WHERE login_id = ?", Long.class, loginId
        );
    }
}
