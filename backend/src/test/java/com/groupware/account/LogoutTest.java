package com.groupware.account;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@AutoConfigureMockMvc
public class LogoutTest {

    private static final String LOGIN_URL = "/api/auth/login";
    private static final String LOGOUT_URL = "/api/auth/logout";
    private static final String TEST_LOGIN_ID = "test_login";
    private static final String TEST_PASSWORD = "bananabananabanana";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    LogoutTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    @DisplayName("로그인한 사람이 로그아웃하면 204를 돌려주고 세션을 끝내며, 세션 쿠키를 지운다.")
    void logoutInvalidatesSession() throws Exception {
        String ip = "192.0.2.20";
        MockHttpSession session = login(ip);

        mockMvc.perform(withIp(post(LOGOUT_URL), ip).session(session).with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("JSESSIONID", 0));
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    @DisplayName("로그아웃하면 이 세션을 연 SUCCESS 기록 ID와 함께 LOGOUT을 남긴다.")
    void logoutRecordsLogoutWithSessionLoginHistoryId() throws Exception {
        String ip = "192.0.2.21";
        MockHttpSession session = login(ip);
        long successId = findLatestId(ip, "SUCCESS");

        mockMvc.perform(withIp(post(LOGOUT_URL), ip).session(session).with(csrf()))
                .andExpect(status().isNoContent());
        LogoutRow logout = jdbcTemplate.queryForObject(
                "SELECT account_id, session_login_history_id, login_failure_type " + "FROM login_history WHERE ip_address = ? AND login_event_type = 'LOGOUT'",
                (rs, rowNum) -> new LogoutRow(
                        rs.getLong("account_id"),
                        rs.getLong("session_login_history_id"),
                        rs.getString("login_failure_type")
                ), ip
        );

        assertThat(logout.accountId()).isEqualTo(findAccountId(TEST_LOGIN_ID));
        assertThat(logout.sessionLoginHistoryId()).isEqualTo(successId);
        assertThat(logout.loginFailureType()).isNull();
    }

    @Test
    @DisplayName("로그인하지 않고 로그아웃을 하면 204를 돌려주고 기록을 남기지 않는다.")
    void logoutWithoutLoginReturnsNoContentAndRecordsNothing() throws Exception {
        String ip = "192.0.2.22";
        mockMvc.perform(withIp(post(LOGOUT_URL), ip).with(csrf()))
                .andExpect(status().isNoContent());
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM login_history WHERE ip_address = ?", Integer.class, ip
        );
        assertThat(count).isZero();
    }

    private MockHttpSession login(String ip) throws Exception {
        String body = """
                {"loginId" : "%s", "password" : "%s"}""".formatted(TEST_LOGIN_ID, TEST_PASSWORD);
        MvcResult result = mockMvc.perform(withIp(post(LOGIN_URL), ip)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(csrf()))
                .andExpect(status().isNoContent())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private MockHttpServletRequestBuilder withIp(MockHttpServletRequestBuilder builder, String ip) {
        return builder.with(request -> {
            request.setRemoteAddr(ip);
            return request;
        });
    }

    private long findLatestId(String ip, String eventType) {
        return jdbcTemplate.queryForObject(
                "SELECT MAX(login_history_id) FROM login_history WHERE ip_address = ? AND login_event_type = ?", Long.class, ip, eventType
        );
    }

    private long findAccountId(String loginId) {
        return jdbcTemplate.queryForObject(
                "SELECT account_id FROM account WHERE login_id = ?", Long.class, loginId
        );
    }

    private record LogoutRow(long accountId, long sessionLoginHistoryId, String loginFailureType) {
    }


}
