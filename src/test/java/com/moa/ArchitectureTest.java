package com.moa;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.assertj.core.api.Assertions.assertThat;

import com.moa.global.exception.BusinessException;
import com.moa.global.exception.ErrorCode;
import com.moa.global.exception.ErrorType;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.persistence.Entity;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

/** 모든 업무 모듈이 같은 헥사고날 구조를 지키는지 검사한다. */
class ArchitectureTest {

    private static final JavaClasses MOA = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.moa");

    @Test
    void everyModuleHasTheSameLayers() {
        classes().that().resideInAPackage("com.moa.*..").and().resideOutsideOfPackage("com.moa.global..")
                .should().resideInAnyPackage("com.moa.*.domain..", "com.moa.*.application..", "com.moa.*.adapter..")
                .check(MOA);
    }

    @Test
    void domainDependsOnlyOnDomain() {
        classes().that().resideInAPackage("com.moa.*.domain..")
                .should().onlyDependOnClassesThat(
                        resideInAnyPackage(
                                "java..", "lombok..", "jakarta.persistence..", "jakarta.validation..", "com.moa.*.domain..")
                                .or(belongToAnyOf(BusinessException.class, ErrorCode.class, ErrorType.class)))
                .check(MOA);
    }

    @Test
    void domainReceivesCurrentTimeFromOutside() {
        noClasses().that().resideInAPackage("com.moa.*.domain..")
                .should().callMethod(Instant.class, "now")
                .orShould().callMethod(LocalDateTime.class, "now")
                .orShould().callMethod(LocalDate.class, "now")
                .check(MOA);
    }

    @Test
    void entitiesHaveNoSetters() {
        noMethods().that().areDeclaredInClassesThat().areAnnotatedWith(Entity.class)
                .should().haveNameMatching("set[A-Z].*")
                .check(MOA);
    }

    @Test
    void applicationDoesNotKnowAdapters() {
        noClasses().that().resideInAPackage("com.moa.*.application..")
                .should().dependOnClassesThat().resideInAPackage("com.moa.*.adapter..")
                .check(MOA);
    }

    @Test
    void inboundAdaptersUseOnlyInboundPortsAndDtos() {
        noClasses().that().resideInAPackage("com.moa.*.adapter.in..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.moa.*.application.service..", "com.moa.*.application.port.out..", "com.moa.*.adapter.out..")
                .orShould().dependOnClassesThat().areAnnotatedWith(Entity.class)
                .check(MOA);
    }

    @Test
    void modulesUseOnlyInboundPortsAndDtosOfOtherModules() {
        var modules = MOA.getPackage("com.moa").getSubpackages().stream()
                .filter(module -> !module.getName().equals("com.moa.global"))
                .toList();
        assertThat(modules).isNotEmpty();
        for (var module : modules) {
            var name = module.getName();
            var published = resideInAnyPackage(
                    name + ".application.port.in..", name + ".application.response..", name + ".domain.request..");
            noClasses().that().resideOutsideOfPackage(name + "..")
                    .should().dependOnClassesThat(resideInAPackage(name + "..").and(not(published)))
                    .check(MOA);
        }
    }

    @Test
    void modulesHaveNoCycles() {
        slices().matching("com.moa.(*)..").should().beFreeOfCycles().check(MOA);
    }

    @Test
    void springDataRepositoriesStayInPersistenceAdapters() {
        classes().that().areAssignableTo(Repository.class)
                .should().resideInAPackage("com.moa.*.adapter.out.persistence..")
                .check(MOA);
    }

    @Test
    void applicationDoesNotKnowHowDataIsStored() {
        noClasses().that().resideInAPackage("com.moa.*.application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework.data.repository..", "org.springframework.data.jpa..", "jakarta.persistence..")
                .check(MOA);
    }

    @Test
    void transactionsStartOnlyInServices() {
        noClasses().that().resideOutsideOfPackage("com.moa.*.application.service..")
                .should().beAnnotatedWith(Transactional.class)
                .check(MOA);
        noMethods().that().areDeclaredInClassesThat().resideOutsideOfPackage("com.moa.*.application.service..")
                .should().beAnnotatedWith(Transactional.class)
                .check(MOA);
    }
}
