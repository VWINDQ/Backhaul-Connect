package com.backhaulconnect;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
class ArchitectureTest {
    @Test void NFR22_24_domainHasNoFrameworkWebOrPersistenceDependency() {
        var classes=new ClassFileImporter().importPackages("com.backhaulconnect");
        noClasses().that().resideInAPackage("..domain..").should().dependOnClassesThat()
            .resideInAnyPackage("org.springframework..","jakarta.persistence..","..web..","..infrastructure..")
            .check(classes);
        slices().matching("com.backhaulconnect.(*)..").should().beFreeOfCycles().check(classes);
    }
}
