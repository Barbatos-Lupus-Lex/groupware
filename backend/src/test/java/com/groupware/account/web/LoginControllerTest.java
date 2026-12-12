package com.groupware.account.web;

import com.groupware.account.AuthenticatedAccount;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@AutoConfigureMockMvc
class LoginControllerTest {

    private static final String TEST_LOGIN_ID = "test_login";
    // 테스트 전용. 개발 DB의 test_login 계정용
    private static final String TEST_PASSWORD = "bananabananabanana";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    LoginControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    @DisplayName("아이디와 비밀번호가 맞으면 204를 돌려준다.")
    void loginSucceedsWithNoContent() throws Exception {
        String ip = "192.0.2.11";
        postLogin(TEST_LOGIN_ID, TEST_PASSWORD, ip)
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

    }

    @Test
    @DisplayName("비밀번호가 틀리면 401과 LOGIN_FAILED를 돌려주고, 이력이 1건 남는다.")
    void wrongPasswordReturnsUnauthorized() throws Exception {
        String ip = "192.0.2.12";
        String wrongPs = "asdfwfffffffff";
        postLogin(TEST_LOGIN_ID, wrongPs, ip)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("LOGIN_FAILED"));

        assertThat(countHistoriesByIp(ip)).isEqualTo(1);
    }

    @Test
    @DisplayName("아이디가 비어있으면 400과 INVALID_REQUEST를 돌려주고, 이력이 남지 않는다.")
    void blankLoginReturnsBadRequest() throws Exception {
        String ip = "192.0.2.13";
        String blankId = "";
        postLogin(blankId, TEST_PASSWORD, ip)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        assertThat(countHistoriesByIp(ip)).isEqualTo(0);
    }

    @Test
    @DisplayName("CSRF 토큰 없이 로그인하면 403을 돌려주고, 이력이 남지 않는다.")
    void loginWithoutCsrfTokenReturnsForbidden() throws Exception {
        String ip = "192.0.2.14";
        mockMvc.perform(loginRequest(TEST_LOGIN_ID, TEST_PASSWORD, ip)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
        assertThat(countHistoriesByIp(ip)).isEqualTo(0);
    }

    @Test
    @DisplayName("JSON 형식이 깨지면 400과 INVALID_REQUEST를 돌려주고, 이력이 남지 않는다.")
    void malformedJsonReturnsBadRequest() throws Exception {
        String ip = "192.0.2.15";
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginId\": ")
                        .with(csrf())
                        .with(request -> {
                            request.setRemoteAddr(ip);
                            return request;
                        }))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        assertThat(countHistoriesByIp(ip)).isEqualTo(0);
    }

    @Test
    @DisplayName("로그인에 성공하면 세션에 인증된 계정(account_id, login_history_id)이 저장된다.")
    void successfulLoginStoresAuthenticatedAccountInSession() throws Exception {
        String ip = "192.0.2.16";
        MvcResult result = postLogin(TEST_LOGIN_ID, TEST_PASSWORD, ip)
                .andExpect(status().isNoContent())
                .andReturn();

        AuthenticatedAccount authenticatedAccount = authenticatedAccountIn(result);
        assertThat(authenticatedAccount.accountId()).isEqualTo(findAccountId(TEST_LOGIN_ID));
        assertThat(authenticatedAccount.loginHistoryId()).isEqualTo(findLoginHistoryIdByIp(ip));

    }

    @Test
    @DisplayName("세션이 있는 채로 로그인하면 세션 ID가 바뀐다.")
    void loginChangesSessionId() throws Exception {
        String ip = "192.0.2.17";
        MockHttpSession session = new MockHttpSession();
        String sessionIdBeforeLogin = session.getId();

        MvcResult result = mockMvc.perform(loginRequest(TEST_LOGIN_ID, TEST_PASSWORD, ip)
                        .session(session)
                        .with(request -> {
                            // 실제 브라우저처럼 JSESSIONID 쿠키로 이 세션을 가리킨 요청으로 만든다
                            request.setRequestedSessionId(sessionIdBeforeLogin);
                            request.setRequestedSessionIdValid(true);
                            return request;
                        })
                        .with(csrf()))
                .andExpect(status().isNoContent())
                .andReturn();
        String sessionIdAfterLogin = result.getRequest().getSession(false).getId();
        assertThat(sessionIdAfterLogin).isNotEqualTo(sessionIdBeforeLogin);
    }

    @Test
    @DisplayName("로그인에 실패하면 세션을 만들지 않는다.")
    void failedLoginCreatesNoSession() throws Exception {
        String ip = "192.0.2.18";
        MvcResult result = postLogin(TEST_LOGIN_ID, "WRONG-PASSWORD-VALUE", ip)
                .andExpect(status().isUnauthorized())
                .andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    @DisplayName("로그인에 성공하면 이전 XSRF-TOKEN 쿠키를 지우는 쿠키를 내려 준다.")
    void successfulLoginClearsXsrfTokenCookie() throws Exception {
        String ip = "192.0.2.19";
        mockMvc.perform(loginRequest(TEST_LOGIN_ID, TEST_PASSWORD, ip)
                        .cookie(new Cookie("XSRF-TOKEN", "token-before-login"))
                        .with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(cookie().value("XSRF-TOKEN", ""))
                .andExpect(cookie().maxAge("XSRF-TOKEN", 0));
    }


    private MockHttpServletRequestBuilder loginRequest(String loginId, String password, String ip) throws Exception {
        String body = """
                {"loginId": "%s", "password": "%s"}
                """.formatted(loginId, password);
        return post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                });

    }

    private ResultActions postLogin(String loginId, String password, String ip) throws Exception {
        return mockMvc.perform(loginRequest(loginId, password, ip).with(csrf()));
    }


    private Integer countHistoriesByIp(String ip) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM login_history WHERE ip_address = ?", Integer.class, ip
        );

    }

    private AuthenticatedAccount authenticatedAccountIn(MvcResult result) {
        HttpSession session = result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        SecurityContext securityContext = (SecurityContext) session.getAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY
        );
        assertThat(securityContext).isNotNull();
        return (AuthenticatedAccount) securityContext.getAuthentication().getPrincipal();
    }

    private Long findAccountId(String loginId) {
        return jdbcTemplate.queryForObject(
                "SELECT account_id FROM account WHERE login_id=?", Long.class, loginId
        );
    }

    private Long findLoginHistoryIdByIp(String ip) {
        return jdbcTemplate.queryForObject(
                "SELECT login_history_id FROM login_history WHERE ip_address =?", Long.class, ip
        );
    }

}
