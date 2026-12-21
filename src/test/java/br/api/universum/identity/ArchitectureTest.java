package br.api.universum.identity;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.persistence.Entity;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * Regras da organização por funcionalidade: um pacote para cada assunto ({@code auth}, {@code user},
 * {@code key}), mais {@code security}, {@code config} e {@code shared}.
 */
class ArchitectureTest {

    private static final String ROOT = "br.api.universum.identity";

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(ROOT);

    @Test
    void packagesHaveNoCycles() {
        slices().matching(ROOT + ".(*)..")
                .should().beFreeOfCycles()
                .check(CLASSES);
    }

    @Test
    void sharedDoesNotDependOnFeatures() {
        noClasses().that().resideInAPackage(ROOT + ".shared..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        ROOT + ".auth..",
                        ROOT + ".user..",
                        ROOT + ".key..",
                        ROOT + ".security..",
                        ROOT + ".config..")
                .check(CLASSES);
    }

    @Test
    void controllersGoThroughTheServices() {
        noClasses().that().haveSimpleNameEndingWith("Controller")
                .should().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
                .orShould().dependOnClassesThat().areAnnotatedWith(Entity.class)
                .because("os controllers chamam os services, não os repositórios nem as entidades")
                .check(CLASSES);
    }
}
