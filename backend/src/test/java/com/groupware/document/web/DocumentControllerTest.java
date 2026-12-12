package com.groupware.document.web;

import com.groupware.account.AuthenticatedAccount;
import com.jayway.jsonpath.JsonPath;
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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

    @Test
    @DisplayName("임시저장을 고치면 200과 정확히 1 오른 version, 작업 저장 시각을 돌려주고, 고친 제목을 저장한다.")
    void updateDraftIncreasesVersionByOne() throws Exception{
        long accountId = regularAccountId();
        long documentId = createDraft(accountId);

        putDraft(accountId, documentId, updateJson(" 고친 제목 ", "고친 본문", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.workingSavedAt").exists());

        Map<String, Object> saved = jdbcTemplate.queryForMap(
                "SELECT title, version FROM document WHERE document_id = ?", documentId
        );

        assertThat(saved.get("title")).isEqualTo("고친 제목");
        assertThat(saved.get("version")).isEqualTo(1);
    }

    @Test
    @DisplayName("다른 사원의 임시저장을 고치면 404와 DOCUMENT_NOT_FOUND를 돌려준다.")
    void otherDrafterCannotSeeDocument() throws Exception {
        long documentId = createDraft(regularAccountId());

        putDraft(otherRegularAccountId(), documentId, updateJson("고친 제목", "고친 본문", 0))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }

    @Test
    @DisplayName("없는 문서를 고치면 404와 DOCUMENT_NOT_FOUND를 돌려준다.")
    void missingDocumentReturnsNotFound() throws Exception {
        putDraft(regularAccountId(), Long.MAX_VALUE, updateJson("고친 제목", "고친 본문", 0))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("DOCUMENT_NOT_FOUND"));
    }


    @Test
    @DisplayName("이미 고쳐진 문서를 옛 version으로 고치면 409와 DOCUMENT_VERSION_CONFLICT를 돌려준다.")
    void staleVersionReturnsConflict() throws Exception {
        long accountId = regularAccountId();
        long documentId = createDraft(accountId);
        putDraft(accountId, documentId, updateJson("첫 고침", "본문", 0))
                .andExpect(status().isOk());

        putDraft(accountId, documentId, updateJson("두 번째 고침", "본문", 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DOCUMENT_VERSION_CONFLICT"));
    }

    @Test
    @DisplayName("고치기 요청에 version이 빠지면 400과 INVALID_REQUEST를 돌려준다.")
    void missingVersionReturnsBadRequest() throws Exception {
        long accountId = regularAccountId();
        long documentId = createDraft(accountId);
        String body = """
                {"title": "고친 제목", "workingContent": {"body": "본문"}, "urgent": false}
                """;

        putDraft(accountId, documentId, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("제목이 공백 하나뿐이면 400과 INVALID_REQUEST를 돌려준다.")
    void ideographicSpaceTitleReturnsBadRequest() throws Exception {
        postDraft(regularAccountId(), draftJson(formId(), "\u3000", "본문"))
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

    private long createDraft(long accountId) throws Exception {
        MvcResult result = postDraft(accountId, draftJson(formId(), "휴가 신청", "본문"))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.parse(result.getResponse().getContentAsString())
                .read("$.documentId", Long.class);
    }

    private ResultActions putDraft(long accountId, long documentId, String body) throws Exception {
        return mockMvc.perform(put("/api/documents/" + documentId)
                .with(csrf())
                .with(authentication(loggedIn(accountId)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String updateJson(String title, String workingBody, int version) {
        return """
                {"title": "%s", "workingContent": {"body": "%s"}, "urgent": false,"version": %d}""".formatted(title, workingBody, version);
    }

    private long otherRegularAccountId() {
        return jdbcTemplate.queryForObject(
                "SELECT MAX(account_id) FROM account WHERE account_type = 'REGULAR'", Long.class);
    }
}
