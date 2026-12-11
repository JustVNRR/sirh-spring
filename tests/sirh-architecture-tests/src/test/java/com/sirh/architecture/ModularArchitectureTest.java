package com.sirh.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RestController;

/**
 * Enforces ADR-01 Modular Monolith & Clean Architecture boundaries automatically on every build.
 */
class ModularArchitectureTest {

    private static final List<String> BUSINESS_MODULES = List.of(
            "identity", "organization", "humanresources", "contracts", "health", "notifications", "internallife");

    private static JavaClasses importedClasses;

    @BeforeAll
    static void importClasses() {
        importedClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.sirh");
    }

    @Test
    void businessModulesMustNeverImportClassesFromOtherBusinessModules() {
        for (String sourceModule : BUSINESS_MODULES) {
            String[] forbiddenOtherModules = BUSINESS_MODULES.stream()
                    .filter(m -> !m.equals(sourceModule))
                    .map(m -> "com.sirh.modules." + m + "..")
                    .toArray(String[]::new);

            noClasses()
                    .that()
                    .resideInAPackage("com.sirh.modules." + sourceModule + "..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(forbiddenOtherModules)
                    .allowEmptyShould(true)
                    .because(
                            "Inter-module communication must exclusively use sirh-building-blocks-application ports or domain events (ADR-01)")
                    .check(importedClasses);
        }
    }

    @Test
    void domainLayerMustRemainFrameworkAndPersistenceFree() {
        noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "..application..",
                        "..infrastructure..",
                        "..presentation..",
                        "org.springframework..",
                        "jakarta.persistence..",
                        "org.hibernate..",
                        "jakarta.servlet..")
                .allowEmptyShould(true)
                .because(
                        "Domain layer must contain pure business rules with zero framework or JPA dependencies (ADR-01)")
                .check(importedClasses);
    }

    @Test
    void applicationLayerMustNotDependOnInfrastructurePresentationOrJpa() {
        noClasses()
                .that()
                .resideInAPackage("..application..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "..infrastructure..",
                        "..presentation..",
                        "jakarta.persistence..",
                        "org.hibernate..",
                        "org.springframework.data..",
                        "org.springframework.web..",
                        "jakarta.servlet..")
                .allowEmptyShould(true)
                .because(
                        "Application layer must remain decoupled from infrastructure, presentation, and Spring Data JPA (ADR-01)")
                .check(importedClasses);
    }

    @Test
    void restControllersMustResideInPresentationOrApiWebPackages() {
        classes()
                .that()
                .areAnnotatedWith(RestController.class)
                .should()
                .resideInAnyPackage("..presentation..", "com.sirh.api.web..")
                .allowEmptyShould(true)
                .because("REST endpoints must only live in module presentation layers or sirh-api web package")
                .check(importedClasses);
    }
}
