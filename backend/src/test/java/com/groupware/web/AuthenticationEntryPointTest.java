package com.groupware.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc; // LoginControllerTest의 import와 다르면 그쪽을 따름
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthenticationEntryPointTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("로그인하지 않고 보호된 주소를 부르면 401, UNAUTHORIZED, 인증 요구 헤더가 온다")
    void unauthenticatedGetReceives401() throws Exception {
        mockMvc.perform(get("/api/test-protected"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.detail").value("로그인이 필요합니다."))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Session realm=\"groupware\""));
    }

    @Test
    @DisplayName("로그인하지 않고 CSRF 토큰 없이 POST하면 진입점보다 CSRF 거절(403)이 먼저 온다")
    void unauthenticatedPostWithoutCsrfReceives403() throws Exception {
        mockMvc.perform(post("/api/test-protected"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
    }
}
