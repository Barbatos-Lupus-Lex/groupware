package com.groupware.architecture;

import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class MapperStatementTest {

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Test
    @DisplayName("모든 @Mapper 메서드에 등록된 SQL이 있다")
    void everyMapperMethodHasStatement() {
        Configuration configuration = sqlSessionFactory.getConfiguration();

        assertThat(configuration.getMapperRegistry().getMappers()).hasSizeGreaterThanOrEqualTo(6);

        List<String> missing = configuration.getMapperRegistry().getMappers().stream()
                .flatMap(mapper -> Arrays.stream(mapper.getDeclaredMethods())
                        .filter(method -> !method.isDefault()
                                && !method.isSynthetic()
                                && !Modifier.isStatic(method.getModifiers()))
                        .map(method -> mapper.getName() + "." + method.getName()))
                .filter(statementId -> !configuration.hasStatement(statementId))
                .toList();

        assertThat(missing).isEmpty();
    }
}
