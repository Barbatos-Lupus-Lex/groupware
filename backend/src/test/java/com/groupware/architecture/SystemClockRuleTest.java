package com.groupware.architecture;

import com.groupware.config.ClockConfig;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.AccessTarget.MethodCallTarget;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class SystemClockRuleTest {

    private static final String REASON = "시각은 Clock Bean으로만 얻어야 테스트의 고정 시계가 "
            + "모든 운영 코드에 적용되기 때문";

    private static final JavaClasses PRODUCTION_CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.groupware");

    private static final DescribedPredicate<JavaMethodCall> NOW_WITHOUT_CLOCK = DescribedPredicate.describe(
            "인자가 Clock 하나가 아닌 java.time의 now()",
            call -> {
                MethodCallTarget target = call.getTarget();
                if (!"now".equals(target.getName())) {
                    return false;
                }

                if (!"java.time".equals(target.getOwner().getPackageName())) {
                    return false;
                }

                List<JavaClass> parameterTypes = target.getRawParameterTypes();
                boolean onlyClock = parameterTypes.size() == 1 && parameterTypes.get(0).isEquivalentTo(Clock.class);
                return !onlyClock;
            }
    );

    @Test
    @DisplayName("운영 코드의 now()는 Clock을 받는 것만 사용한다.")
    void nowIsCalledOnlyWithClock() {
        ArchRule rule = noClasses()
                .should().callMethodWhere(NOW_WITHOUT_CLOCK)
                .because(REASON);
        rule.check(PRODUCTION_CLASSES);
    }


    @Test
    @DisplayName("실제 시계(Clock.system...)는 ClockConfig에서만 만든다.")
    void systemClockIsCreatedOnlyInClockConfig() {
        ArchRule rule = noClasses()
                .that().doNotHaveFullyQualifiedName(ClockConfig.class.getName())
                .should().callMethod(Clock.class, "system", ZoneId.class)
                .orShould().callMethod(Clock.class, "systemUTC")
                .orShould().callMethod(Clock.class, "systemDefaultZone")
                .because(REASON);
        rule.check(PRODUCTION_CLASSES);
    }
}
