package com.oyko.architecture;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages = "com.oyko")
class ArchitectureTest {

    @ArchTest
    static final ArchRule layered_architecture =
        layeredArchitecture().consideringAllDependencies()
            .layer("Presentation").definedBy("..presentation..")
            .layer("Domain").definedBy("..domain..")
            .layer("Data").definedBy("..data..")
            .layer("Converter").definedBy("..converter..")
            .whereLayer("Presentation").mayNotBeAccessedByAnyLayer()
            .whereLayer("Data").mayOnlyBeAccessedByLayers("Domain", "Converter")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule domain_should_not_depend_on_jpa =
        noClasses().that().resideInAPackage("..domain.entity..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "jakarta.persistence..", "org.springframework.data..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule domain_should_not_depend_on_web =
        noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "org.springframework.web..", "jakarta.servlet..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule presentation_should_not_depend_on_data =
        noClasses().that().resideInAPackage("..presentation..")
            .should().dependOnClassesThat().resideInAPackage("..data..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule modules_should_not_have_cycles =
        slices().matching("com.oyko.(*)..")
            .should().beFreeOfCycles()
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule controllers_naming =
        classes().that().areAnnotatedWith(RestController.class)
            .should().haveSimpleNameEndingWith("Resource")
            .orShould().haveSimpleNameEndingWith("Controller")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule services_naming =
        classes().that().areAnnotatedWith(Service.class)
            .should().haveSimpleNameEndingWith("Service")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule repositories_naming =
        classes().that().areAnnotatedWith(Repository.class)
            .should().haveSimpleNameEndingWith("Repository")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule converters_naming =
        classes().that().resideInAPackage("..converter..")
            .and().areAnnotatedWith(Component.class)
            .should().haveSimpleNameEndingWith("Converter")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule controllers_in_rest_package =
        classes().that().areAnnotatedWith(RestController.class)
            .should().resideInAPackage("..presentation.rest..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule services_in_service_package =
        classes().that().areAnnotatedWith(Service.class)
            .should().resideInAPackage("..domain.service..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule jpa_models_in_data_model_package =
        classes().that().areAnnotatedWith(Entity.class)
            .should().resideInAPackage("..data.model..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule no_java_util_date =
        noClasses().should().dependOnClassesThat()
            .haveFullyQualifiedName("java.util.Date")
            .as("Use java.time API instead of java.util.Date")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule no_field_injection =
        noFields().should().beAnnotatedWith(
            org.springframework.beans.factory.annotation.Autowired.class)
            .as("Use constructor injection")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule transactional_only_on_services =
        classes().that().areAnnotatedWith(Transactional.class)
            .should().resideInAPackage("..domain.service..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule no_system_out =
        noClasses().that().resideInAPackage("com.oyko..")
            .should().accessClassesThat().belongToAnyOf(System.class)
            .as("Use SLF4J logger instead of System.out/err")
            .allowEmptyShould(true);
}
