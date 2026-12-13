package com.groupware.document.persistence;

import com.groupware.account.WithRegularAccount;
import com.groupware.common.CurrentAccountProvider;
import com.groupware.document.domain.CurrentFormVersion;
import com.groupware.document.domain.Document;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class DocumentRepositoryTest {

    private static final String FORM_CODE = "DRAFT_GENERAL";
    private static final String BODY_WITH_QUOTES = "그는 \"좋다\"고 했다\n둘째 줄";
    private static final String SELECT_CURRENT_FORM_VERSION = """
            SELECT v.form_version_id,
                   v.disclosure_scope_type
            FROM  form f
            JOIN  form_version v ON f.form_id = v.form_id
            WHERE f.form_id = ?
            AND   f.active = 'Y'
            ORDER BY v.form_version_number DESC
            LIMIT 1
            """;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private CurrentAccountProvider currentAccountProvider;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Clock clock;

    @Test
    @WithRegularAccount
    @DisplayName("새 임시저장 문서를 저장하면 DRAFT, version 0으로 저장되고 감사 컬럼은 로그인한 계정으로 채워진다.")
    void savesNewDraft() {
        Long formId = jdbcTemplate.queryForObject(
                "SELECT form_id FROM form WHERE form_code = ?", Long.class, FORM_CODE
        );
        CurrentFormVersion formVersion = findCurrentFormVersion(formId);

        Long accountId = currentAccountProvider.currentAccountId();
        Long drafterEmployeeId = jdbcTemplate.queryForObject(
                "SELECT employee_id FROM account WHERE account_id = ?", Long.class, accountId
        );

        Document document = Document.draft(formVersion, drafterEmployeeId, "휴가 신청", BODY_WITH_QUOTES, true, LocalDateTime.now(clock));
        Long documentId = documentRepository.save(document);

        Map<String, Object> saved = jdbcTemplate.queryForMap("""
                SELECT document_status,
                       form_version_id,
                       title,
                       drafter_employee_id,
                       disclosure_scope_type,
                       urgent,
                       working_content->>'$.body' AS body,
                       created_by,
                       updated_by,
                       created_at,
                       version
                FROM   document
                WHERE  document_id = ?
                """, documentId);
        assertThat(documentId).isNotNull();
        assertThat(saved.get("document_status")).isEqualTo("DRAFT");
        assertThat(saved.get("form_version_id")).isEqualTo(formVersion.formVersionId());
        assertThat(saved.get("title")).isEqualTo("휴가 신청");
        assertThat(saved.get("drafter_employee_id")).isEqualTo(drafterEmployeeId);
        assertThat(saved.get("disclosure_scope_type")).isEqualTo(formVersion.disclosureScopeType());
        assertThat(saved.get("urgent")).isEqualTo("Y");
        assertThat(saved.get("body")).isEqualTo(BODY_WITH_QUOTES);
        assertThat(saved.get("created_by")).isEqualTo(accountId);
        assertThat(saved.get("updated_by")).isEqualTo(accountId);
        assertThat(saved.get("created_at")).isNotNull();
        assertThat(saved.get("version")).isEqualTo(0);
    }

    private CurrentFormVersion findCurrentFormVersion(long formId) {
        return jdbcTemplate.queryForObject(
                SELECT_CURRENT_FORM_VERSION,
                (rs, rowNum) -> new CurrentFormVersion(
                        rs.getLong("form_version_id"),
                        rs.getString("disclosure_scope_type")),
                formId);
    }


}
