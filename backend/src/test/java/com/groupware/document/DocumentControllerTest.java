package com.groupware.document;

import com.groupware.account.AuthenticatedAccount;
import com.jayway.jsonpath.JsonPath;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@AutoConfigureMockMvc
public class DocumentControllerTest {

    private static final String FORM_CODE = "DRAFT_GENERAL";
    private static final long UNUSED_LOGIN_HISTORY_ID = 1L;
    private static final long MISSING_FORM_ID = Long.MAX_VALUE;

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    DocumentControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Test
    @DisplayName("사원 계정이 임시저장을 만들면 201과 문서번호, version 0을 돌려주고, 제목의 앞뒤 공백은 지워서 저장한다.")
    void createDraftReturnsCreated() throws Exception {
        String body = draftJson(formId(), " 휴가 신청 ", "휴가를 신청합니다.");

        MvcResult result = postDraft(regularAccountId(), body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentId").isNumber())
                .andExpect(jsonPath("$.version").value(0))
                .andReturn();

        Number documentId = JsonPath.read(result.getResponse().getContentAsString(), "$.documentId");
        String savedTitle = jdbcTemplate.queryForObject(
                "SELECT title FROM document WHERE document_id = ?", String.class, documentId
        );
        assertThat(savedTitle).isEqualTo("휴가 신청");
    }

    @Test
    @DisplayName("비상 계정이 임시저장을 만들면 403과 DRAFTER_NOT_EMPLOYEE를 돌려준다")
    void emergencyAccountCannotCreateDraft() throws Exception {
        postDraft(emergencyAccountId(), draftJson(formId(), "휴가 신청", "본문"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("DRAFTER_NOT_EMPLOYEE"));
    }

    @Test
    @DisplayName("존재하지 않는 양식으로 임시저장을 만들면 404와 FORM_NOT_AVAILABLE을 돌려준다.")
    void missingFormReturnsNotFound() throws Exception {
        postDraft(regularAccountId(), draftJson(MISSING_FORM_ID, "휴가 신청", "본문"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FORM_NOT_AVAILABLE"));
    }

    @Test
    @DisplayName("요청에 workingContent가 빠지면 400과 INVALID_REQUEST를 돌려준다.")
    void missingWorkingContentReturnsBadRequest() throws Exception {

        String body = """
                {"formId": %d, "title": "휴가 신청", "urgent": false}""".formatted(formId());

        postDraft(regularAccountId(), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("제목이 공백뿐이면 400과 INVALID_REQUEST를 돌려준다.")
    void blankTitleReturnsBadRequest() throws Exception {
        postDraft(regularAccountId(), draftJson(formId(), "    ", "본문"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }


    private ResultActions postDraft(long accountId, String body) throws Exception {
        return mockMvc.perform(post("/api/documents")
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        );
    }

    private String draftJson(long formId, String title, String workingBody) {
        return """
                {"formId": %d, "title": "%s", "workingContent": {"body": "%s"}, "urgent": false}""".formatted(formId, title, workingBody);
    }

    private long formId() {
        return jdbcTemplate.queryForObject(
                "SELECT form_id FROM form WHERE form_code =?", Long.class, FORM_CODE
        );
    }

    private long regularAccountId() {
        return jdbcTemplate.queryForObject(
                "SELECT MIN(account_id) FROM account WHERE account_type = 'REGULAR'", Long.class
        );
    }

    private long emergencyAccountId() {
        return jdbcTemplate.queryForObject(
                "SELECT account_id FROM account WHERE account_type = 'EMERGENCY'", Long.class);
    }

    private Authentication loggedIn(long accountId) {
        AuthenticatedAccount authenticatedAccount = new AuthenticatedAccount(accountId, UNUSED_LOGIN_HISTORY_ID);
        return UsernamePasswordAuthenticationToken.authenticated(authenticatedAccount, null, List.of());
    }
}
