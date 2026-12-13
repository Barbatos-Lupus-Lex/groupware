package com.groupware.document.persistence;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import tools.jackson.databind.json.JsonMapper;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class WorkingContentTypeHandler extends BaseTypeHandler<String> {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, String body, JdbcType jdbcType) throws SQLException {
        ps.setString(i,JSON_MAPPER.writeValueAsString(new StoredWorkingContent(body)));
    }

    @Override
    public String getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return toBody(rs.getString(columnName));
    }

    @Override
    public String getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return toBody(rs.getString(columnIndex));
    }

    @Override
    public String getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return toBody(cs.getString(columnIndex));
    }

    private String toBody(String json) {
        if (json == null) {
            return null;
        }
        return JSON_MAPPER.readValue(json, StoredWorkingContent.class).body();
    }
}
