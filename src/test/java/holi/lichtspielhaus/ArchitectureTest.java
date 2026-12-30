package holi.lichtspielhaus;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import org.jmolecules.archunit.JMoleculesArchitectureRules;
import org.jmolecules.archunit.JMoleculesDddRules;
import org.jmolecules.ddd.types.Repository;
import org.junit.jupiter.api.Test;
import org.mapstruct.Mapper;
import org.springframework.modulith.core.ApplicationModules;

@AnalyzeClasses(packages = "holi.lichtspielhaus", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule CORE_KENNT_KEINE_OBSERVABILITY = noClasses()
            .that().resideInAnyPackage("..domain..", "..application..")
            .should().dependOnClassesThat().resideInAnyPackage("io.micrometer..", "io.opentelemetry..");

    // Verhindert u. a., dass ein Use Case das generierte ApiDelegate implementiert
    @ArchTest
    static final ArchRule CORE_KENNT_KEINE_ADAPTER = noClasses()
            .that().resideInAnyPackage("..domain..", "..application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..infrastructure..", "org.springframework.web..", "org.springframework.http..");

    @ArchTest
    static final ArchRule DDD_BAUSTEINE = JMoleculesDddRules.all();

    @ArchTest
    static final ArchRule ONION_ARCHITEKTUR = JMoleculesArchitectureRules.ensureOnionSimple();

    // Die Onion-Regel übergeht Klassen ohne Ring stillschweigend
    @ArchTest
    static final ArchRule JEDE_KLASSE_LIEGT_IN_EINEM_RING = classes()
            .that().resideInAPackage("holi.lichtspielhaus.*..")
            .and().resideOutsideOfPackage("..generated..")
            .and().doNotHaveSimpleName("package-info")
            .should(ArchCondition.from(new LiegtInEinemRing()));

    // Innerhalb des Infrastruktur-Rings erlaubt die Onion-Regel jeden Zugriff
    @ArchTest
    static final ArchRule PERSISTENZ_NUR_UEBER_USE_CASES = noClasses()
            .that().resideInAPackage("..infrastructure..")
            .and().resideOutsideOfPackage("..infrastructure.persistence..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure.persistence..")
            .orShould().dependOnClassesThat().areAssignableTo(Repository.class);

    // Spring Modulith erlaubt jeden Zugriff auf freigegebene Typen; hier darf ihn nur ein Adapter nutzen
    @ArchTest
    static final ArchRule ANDERE_MODULE_NUR_UEBER_PORT_UND_ADAPTER = slices()
            .matching("holi.lichtspielhaus.(*).[application|domain]..")
            .should().notDependOnEachOther();

    @ArchTest
    static final ArchRule MAPPER_NUTZEN_MAPSTRUCT = classes()
            .that().resideInAPackage("..infrastructure..")
            .and().haveSimpleNameEndingWith("Mapper")
            .should().beAnnotatedWith(Mapper.class);

    // Ausgenommen: main und vom Compiler oder von Lombok erzeugte Methoden
    @ArchTest
    static final ArchRule STATISCH_NUR_FACTORIES_UND_BUILDER = methods()
            .that().areStatic()
            .and().doNotHaveModifier(JavaModifier.SYNTHETIC)
            .and().haveNameNotMatching("main|\\$.*")
            .and().areDeclaredInClassesThat().resideOutsideOfPackage("..generated..")
            .should(ArchCondition.from(new IstFactoryOderBuilder()));

    @Test
    void modulstrukturIstGueltig() {
        ApplicationModules.of(ReservierungApplication.class).verify();
    }
}
