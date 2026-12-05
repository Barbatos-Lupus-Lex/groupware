package com.groupware.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

class ControllerTransactionRuleTest {

    private static final String JAKARTA_TRANSACTIONAL = "jakarta.transaction.Transactional";
    private static final String REASON = "컨트롤러가 던지는 업무 예외(LOGIN_FAILED 등)가 바깥 트랜잭션을 롤백시켜 "
            + "서비스가 남긴 로그인 실패 기록까지 지우기 때문";

    private static final JavaClasses PRODUCTION_CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.groupware");

    @Test
    @DisplayName("컨트롤러 클래스에는 @Transactional을 붙이지 않는다.")
    void controllerClassesAreNotTransactional() {
        ArchRule rule = noClasses()
                .that().areAnnotatedWith(RestController.class)
                .or().areAnnotatedWith(Controller.class)
                .should().beAnnotatedWith(Transactional.class)
                .orShould().beAnnotatedWith(JAKARTA_TRANSACTIONAL)
                .because(REASON);
        rule.check(PRODUCTION_CLASSES);
    }

    @Test
    @DisplayName("컨트롤러 메서드에는 @Transactional을 붙이지 않는다.")
    void controllerMethodsAreNotTransactional() {
        ArchRule rule = noMethods()
                .that().areDeclaredInClassesThat().areAnnotatedWith(RestController.class)
                .or().areDeclaredInClassesThat().areAnnotatedWith(Controller.class)
                .should().beAnnotatedWith(Transactional.class)
                .orShould().beAnnotatedWith(JAKARTA_TRANSACTIONAL)
                .because(REASON);

        rule.check(PRODUCTION_CLASSES);
    }
}
