package com.groupware.document.persistence;

import com.groupware.document.domain.value.ContentHash;
import com.groupware.document.domain.value.DocumentVersion;
import com.groupware.document.domain.value.DrafterSignature;
import lombok.Getter;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Getter
class DocumentVersionInsert {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private final long documentId;
    private final int submissionRound;
    private final long formVersionId;
    private final String content;
    private final String rendererVersion;
    private final String contentHash;
    private final long approvalRuleId;
    private final BigDecimal ruleConditionValue;
    private final String drafterName;
    private final String drafterDepartmentName;
    private final String drafterGradeName;
    private final String drafterDutyName;

    private LocalDateTime createdAt;
    private Long createdBy;

    DocumentVersionInsert(long documentId, DocumentVersion documentVersion) {
        Objects.requireNonNull(documentVersion, "documentVersion");
        DrafterSignature drafterSignature = documentVersion.drafterSignature();
        this.documentId = documentId;
        this.submissionRound = documentVersion.submissionRound();
        this.formVersionId = documentVersion.formVersionId();
        this.content = JSON_MAPPER.writeValueAsString(new StoredWorkingContent(documentVersion.body()));
        this.rendererVersion = documentVersion.rendererVersion();
        this.contentHash = ContentHash.of(content, formVersionId, rendererVersion).value();
        this.approvalRuleId = documentVersion.approvalRuleId();
        this.ruleConditionValue = documentVersion.ruleConditionValue();
        this.drafterName = drafterSignature.name();
        this.drafterDepartmentName = drafterSignature.departmentName();
        this.drafterGradeName = drafterSignature.gradeName();
        this.drafterDutyName = drafterSignature.dutyName();
    }
}
