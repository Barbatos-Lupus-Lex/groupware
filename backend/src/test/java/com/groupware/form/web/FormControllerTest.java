package com.groupware.form.web;

import com.groupware.account.AuthenticatedAccount;
import com.groupware.form.FormFixture;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@AutoConfigureMockMvc
public class FormControllerTest {

    private static final long LOGIN_HISTORY_ID = 4321L;
    private static final String FORMS = "/api/forms";
    private static final String BODY_TEMPLATE =
            "{\"fields\": [{\"key\": \"body\", \"label\": \"내용\", \"type\": \"textarea\", \"required\": true}]}";

    private final MockMvc mockMvc;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    private long accountId;
    private String suffix;
    private long activeFormId;
    private long currentVersionId;
    private long inactiveFormId;

    @Autowired
    FormControllerTest(MockMvc mockMvc, JdbcTemplate jdbcTemplate, Clock clock) {
        this.mockMvc = mockMvc;
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
    }

    @BeforeEach
    void setUp() {
        accountId = findFirstRegularAccountId();
        suffix = UUID.randomUUID().toString().substring(0, 8);
        FormFixture form = FormFixture.prepare(jdbcTemplate, accountId, clock);

        activeFormId = form.activeForm();
        form.formVersion(activeFormId, 1, "옛 이름 " + suffix, BODY_TEMPLATE);
        currentVersionId = form.formVersion(activeFormId, 2, "새 이름 " + suffix, BODY_TEMPLATE);

        inactiveFormId = form.inactiveForm();
        form.formVersion(inactiveFormId, 1, "쓰지 않는 양식 " + suffix, BODY_TEMPLATE);
    }

    @Test
    @DisplayName("양식 목록에는 사용 중인 양식만 가장 큰 버전의 이름으로 나오고, 사용하지 않는 양식은 빠진다.")
    void formsShowCurrentVersionNameOfActiveFormsOnly() throws Exception {
        request(FORMS)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.formId == " + activeFormId + ")].formName").value(contains("새 이름 " + suffix)))
                .andExpect(jsonPath("$[?(@.formId == " + inactiveFormId + ")]").isEmpty());
    }

    @Test
    @DisplayName("양식 하나를 열면 가장 큰 버전의 틀이 문자열이 아니라 객체로 온다.")
    void formTemplateComesAsObject() throws Exception {
        request(FORMS + "/" + activeFormId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.formId").value(activeFormId))
                .andExpect(jsonPath("$.formVersionId").value(currentVersionId))
                .andExpect(jsonPath("$.formName").value("새 이름 " + suffix))
                .andExpect(jsonPath("$.template.fields.length()").value(1))
                .andExpect(jsonPath("$.template.fields[0].key").value("body"))
                .andExpect(jsonPath("$.template.fields[0].type").value("textarea"))
                .andExpect(jsonPath("$.template.fields[0].required").value(true));
    }

    @Test
    @DisplayName("사용하지 않는 양식과 없는 양식은 404 FORM_NOT_AVAILABLE이다.")
    void unavailableFormIsNotFound() throws Exception {
        for (long formId : List.of(inactiveFormId, Long.MAX_VALUE)) {
            request(FORMS + "/" + formId)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FORM_NOT_AVAILABLE"));
        }
    }

    @Test
    @DisplayName("로그인하지 않으면 양식 목록은 401이다.")
    void formsNeedLogin() throws Exception {
        mockMvc.perform(get(FORMS))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions request(String url) throws Exception {
        return mockMvc.perform(get(url).with(authentication(loggedIn(accountId))));
    }

    private Authentication loggedIn(long accountId) {
        AuthenticatedAccount authenticatedAccount = new AuthenticatedAccount(accountId, LOGIN_HISTORY_ID);
        return UsernamePasswordAuthenticationToken.authenticated(authenticatedAccount, null, List.of());
    }

    private long findFirstRegularAccountId() {
        return jdbcTemplate.queryForObject(
                "SELECT MIN(account_id) FROM account WHERE account_type = 'REGULAR'", Long.class);
    }
}
