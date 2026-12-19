package com.groupware.form;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FormTemplateFieldsTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    @Test
    @DisplayName("본문 한 칸 틀을 읽으면 칸 하나가 나오고, 적지 않은 maxLength는 비어 있다.")
    void readsBodyOnlyTemplate() {
        FormTemplateFields template = JSON_MAPPER.readValue(
                "{\"fields\": [{\"key\": \"body\", \"label\": \"내용\", \"type\": \"textarea\", \"required\": true}]}",
                FormTemplateFields.class);

        assertThat(template.fields()).hasSize(1);
        FormField body = template.fields().get(0);
        assertThat(body.key()).isEqualTo("body");
        assertThat(body.type()).isEqualTo("textarea");
        assertThat(body.required()).isTrue();
        assertThat(body.maxLength()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"feilds\": [{\"key\": \"body\", \"label\": \"내용\", \"type\": \"textarea\", \"required\": true}]}",
            "{\"fields\": []}"
    })
    @DisplayName("fields가 없거나, fields 이름을 틀렸거나, 칸이 하나도 없으면 읽기에 실패한다.")
    void templateWithoutFieldsFails(String json) {
        assertThatThrownBy(() -> JSON_MAPPER.readValue(json, FormTemplateFields.class))
                .isInstanceOf(JacksonException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"fields\": [{\"key\": \"body\", \"label\": \"내용\", \"type\": \"textarea\", \"requird\": true}]}",
            "{\"fields\": [{\"key\": \"body\", \"lable\": \"내용\", \"type\": \"textarea\", \"required\": true}]}",
            "{\"fields\": [{\"key\": \"body\", \"label\": \"내용\", \"required\": true}]}",
            "{\"fields\": [{\"key\": \"body\", \"label\": \"내용\", \"type\": \"textarea\", \"required\": true, \"maxLength\": 0}]}"
    })
    @DisplayName("칸 속성 이름을 틀렸거나 빠뜨렸거나 maxLength가 1보다 작으면 읽기에 실패한다.")
    void fieldWithWrongAttributeFails(String json) {
        assertThatThrownBy(() -> JSON_MAPPER.readValue(json, FormTemplateFields.class))
                .isInstanceOf(JacksonException.class);
    }
}
