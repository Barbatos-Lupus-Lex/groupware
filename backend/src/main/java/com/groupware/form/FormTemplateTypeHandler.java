package com.groupware.form;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import tools.jackson.databind.json.JsonMapper;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class FormTemplateTypeHandler extends BaseTypeHandler<FormTemplateFields> {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, FormTemplateFields template, JdbcType jdbcType) throws SQLException {
        ps.setString(i, JSON_MAPPER.writeValueAsString(template));
    }

    @Override
    public FormTemplateFields getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return toTemplate(rs.getString(columnName));
    }

    @Override
    public FormTemplateFields getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return toTemplate(rs.getString(columnIndex));
    }

    @Override
    public FormTemplateFields getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return toTemplate(cs.getString(columnIndex));
    }

    private FormTemplateFields toTemplate(String json) {
        if (json == null) {
            return null;
        }
        return JSON_MAPPER.readValue(json, FormTemplateFields.class);
    }
}
