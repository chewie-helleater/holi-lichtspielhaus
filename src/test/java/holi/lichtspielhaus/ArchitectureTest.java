package holi.lichtspielhaus;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

@AnalyzeClasses(packages = "holi.lichtspielhaus", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    // allowEmptyShould: bis zum ersten Modul gibt es weder domain noch application
    @ArchTest
    static final ArchRule CORE_KENNT_KEINE_OBSERVABILITY = noClasses()
            .that().resideInAnyPackage("..domain..", "..application..")
            .should().dependOnClassesThat().resideInAnyPackage("io.micrometer..", "io.opentelemetry..")
            .allowEmptyShould(true);

    @Test
    void modulstrukturIstGueltig() {
        ApplicationModules.of(ReservierungApplication.class).verify();
    }
}
