package com.moa;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaPackage;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.data.repository.Repository;

/** 모든 업무 모듈이 같은 헥사고날 구조를 지키는지 검사한다. */
class ArchitectureTest {

    private static final JavaClasses MOA = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.moa");

    @Test
    void everyModuleHasTheSameLayers() {
        classes().that().resideInAPackage("com.moa.*..")
                .should().resideInAnyPackage("com.moa.*.domain..", "com.moa.*.application..", "com.moa.*.adapter..")
                .check(MOA);
    }

    @Test
    void domainUsesOnlyPlainJava() {
        classes().that().resideInAPackage("com.moa.*.domain..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "com.moa.*.domain..")
                .check(MOA);
    }

    @Test
    void applicationDoesNotKnowAdapters() {
        noClasses().that().resideInAPackage("com.moa.*.application..")
                .should().dependOnClassesThat().resideInAPackage("com.moa.*.adapter..")
                .check(MOA);
    }

    @Test
    void modulesUseOnlyTheApplicationOfOtherModules() {
        var modules = MOA.getPackage("com.moa").getSubpackages();
        assertThat(modules).isNotEmpty();
        for (JavaPackage module : modules) {
            noClasses().that().resideOutsideOfPackage(module.getName() + "..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            module.getName() + ".domain..",
                            module.getName() + ".adapter..",
                            module.getName() + ".application.port..")
                    .check(MOA);
        }
    }

    @Test
    void modulesHaveNoCycles() {
        slices().matching("com.moa.(*)..").should().beFreeOfCycles().check(MOA);
    }

    @Test
    void repositoriesAreHiddenInsideTheirPackage() {
        classes().that().areAssignableTo(Repository.class)
                .should().bePackagePrivate()
                .check(MOA);
    }
}
