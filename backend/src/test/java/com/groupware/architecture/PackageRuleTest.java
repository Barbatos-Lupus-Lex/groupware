package com.groupware.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.apache.ibatis.annotations.Mapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

public class PackageRuleTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.groupware");

    @ParameterizedTest
    @ValueSource(strings = {"account", "document", "form", "numbering", "organization"})
    @DisplayName("다른 도메인은 도메인 바로 아래에 공개한 것만 사용한다.")
    void otherDomainsUseOnlyTopLevelPackage(String domain) {
        String base = "com.groupware." + domain;

        noClasses().that().resideOutsideOfPackage(base + "..")
                .should().dependOnClassesThat().resideInAnyPackage(base + ".*..")
                .check(CLASSES);
    }

    @Test
    @DisplayName("계층은 web → service → domain ← persistence 방향으로만 쓴다")
    void layersDependOnlyInAllowedDirection() {
        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("Web").definedBy("com.groupware.*.web..")
                .layer("Service").definedBy("com.groupware.*.service..")
                .layer("Domain").definedBy("com.groupware.*.domain..")
                .layer("Persistence").definedBy("com.groupware.*.persistence..")
                .whereLayer("Web").mayNotBeAccessedByAnyLayer()
                .whereLayer("Service").mayOnlyBeAccessedByLayers("Web")
                .whereLayer("Persistence").mayOnlyBeAccessedByLayers("Service")
                .whereLayer("Domain").mayOnlyBeAccessedByLayers("Service", "Persistence")
                .check(CLASSES);
    }

    @Test
    @DisplayName("문서 서비스의 기능 폴더는 서로 부르지 않는다")
    void documentServiceFeaturesDoNotDependOnEachOther() {
        slices().matching("com.groupware.document.service.(*)..")
                .should().notDependOnEachOther()
                .check(CLASSES);
    }

    @Test
    @DisplayName("@Mapper 인터페이스는 public으로 열지 않는다")
    void mappersAreNotPublic() {
        noClasses().that().areAnnotatedWith(Mapper.class)
                .should().bePublic()
                .check(CLASSES);
    }
}
