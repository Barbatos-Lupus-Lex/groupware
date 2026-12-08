package com.groupware.common;

import lombok.RequiredArgsConstructor;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * INSERT, UPDATE 직전에 공통 컬럼(등록자, 등록 시각, 수정자, 수정 시각)에 들어갈 값을 파라미터 객체의 필드에 채운다.
 * createdBy 또는 updatedBy 필드가 있는 객체만 다룬다.
 * LoginHistory처럼 _By 필드가 없는 객체와 Map 파라미터는 건드리지 않는다(로그인시각-가: 로그인 시각은 LoginService가 정한다).
 * version은 다루지 않는다.
 */
@Intercepts(@Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}))
@Component
@RequiredArgsConstructor
class AuditColumnInterceptor implements Interceptor {

    private static final String CREATED_AT = "createdAt";
    private static final String CREATED_BY = "createdBy";
    private static final String UPDATED_AT = "updatedAt";
    private static final String UPDATED_BY = "updatedBy";

    private final CurrentAccountProvider currentAccountProvider;
    private final Clock clock;

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        MappedStatement statement = (MappedStatement) invocation.getArgs()[0];
        Object parameter = invocation.getArgs()[1];
        SqlCommandType commandType = statement.getSqlCommandType();

        if (isWrite(commandType) && parameter != null && !(parameter instanceof Map)) {
            MetaObject metaObject = statement.getConfiguration().newMetaObject(parameter);
            if (metaObject.hasSetter(CREATED_BY) || metaObject.hasSetter(UPDATED_BY)) {
                fill(metaObject, commandType);
            }
        }
        return invocation.proceed();
    }

    private boolean isWrite(SqlCommandType commandType) {
        return commandType == SqlCommandType.INSERT || commandType == SqlCommandType.UPDATE;
    }

    private void fill(MetaObject metaObject, SqlCommandType commandType) {
        Long accountId = currentAccountProvider.currentAccountId();
        LocalDateTime now = LocalDateTime.now(clock);

        if (commandType == SqlCommandType.INSERT) {
            setIfPresent(metaObject, CREATED_AT, now);
            setIfPresent(metaObject, CREATED_BY, accountId);
        }
        setIfPresent(metaObject, UPDATED_AT, now);
        setIfPresent(metaObject, UPDATED_BY, accountId);

    }

    private void setIfPresent(MetaObject metaObject, String name, Object value) {
        if (metaObject.hasSetter(name)) {
            metaObject.setValue(name, value);
        }
    }
}
