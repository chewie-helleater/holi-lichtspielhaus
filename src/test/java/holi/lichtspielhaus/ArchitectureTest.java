package holi.lichtspielhaus;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaPackage;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import java.util.Optional;
import java.util.stream.Stream;
import org.jmolecules.architecture.onion.simplified.ApplicationRing;
import org.jmolecules.architecture.onion.simplified.DomainRing;
import org.jmolecules.architecture.onion.simplified.InfrastructureRing;
import org.jmolecules.archunit.JMoleculesArchitectureRules;
import org.jmolecules.archunit.JMoleculesDddRules;
import org.jmolecules.ddd.types.Repository;
import org.junit.jupiter.api.Test;
import org.mapstruct.Mapper;
import org.springframework.modulith.core.ApplicationModules;

@AnalyzeClasses(packages = "holi.lichtspielhaus", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    // allowEmptyShould: bis zum ersten Modul gibt es weder domain noch application
    @ArchTest
    static final ArchRule CORE_KENNT_KEINE_OBSERVABILITY = noClasses()
            .that().resideInAnyPackage("..domain..", "..application..")
            .should().dependOnClassesThat().resideInAnyPackage("io.micrometer..", "io.opentelemetry..")
            .allowEmptyShould(true);

    // Verhindert u. a., dass ein Use Case das generierte ApiDelegate implementiert
    @ArchTest
    static final ArchRule CORE_KENNT_KEINE_ADAPTER = noClasses()
            .that().resideInAnyPackage("..domain..", "..application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..infrastructure..", "org.springframework.web..", "org.springframework.http..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule DDD_BAUSTEINE = JMoleculesDddRules.all().allowEmptyShould(true);

    @ArchTest
    static final ArchRule ONION_ARCHITEKTUR = JMoleculesArchitectureRules.ensureOnionSimple().allowEmptyShould(true);

    // Die Onion-Regel übergeht Klassen ohne Ring stillschweigend
    @ArchTest
    static final ArchRule JEDE_KLASSE_LIEGT_IN_EINEM_RING = classes()
            .that().resideInAPackage("holi.lichtspielhaus.*..")
            .and().resideOutsideOfPackage("..generated..")
            .and().doNotHaveSimpleName("package-info")
            .should(ArchCondition.from(describe("in einem Ring liegen", ArchitectureTest::liegtInEinemRing)))
            .allowEmptyShould(true);

    // Innerhalb des Infrastruktur-Rings erlaubt die Onion-Regel jeden Zugriff
    @ArchTest
    static final ArchRule PERSISTENZ_NUR_UEBER_USE_CASES = noClasses()
            .that().resideInAPackage("..infrastructure..")
            .and().resideOutsideOfPackage("..infrastructure.persistence..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure.persistence..")
            .orShould().dependOnClassesThat().areAssignableTo(Repository.class)
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule MAPPER_NUTZEN_MAPSTRUCT = classes()
            .that().resideInAPackage("..infrastructure..")
            .and().haveSimpleNameEndingWith("Mapper")
            .should().beAnnotatedWith(Mapper.class)
            .allowEmptyShould(true);

    @Test
    void modulstrukturIstGueltig() {
        ApplicationModules.of(ReservierungApplication.class).verify();
    }

    // Die Annotation an einem Paket gilt auch für dessen Unterpakete
    private static boolean liegtInEinemRing(JavaClass klasse) {
        return Stream.iterate(Optional.of(klasse.getPackage()), Optional::isPresent, paket -> paket.get().getParent())
                .map(Optional::get)
                .anyMatch(ArchitectureTest::istRing);
    }

    private static boolean istRing(JavaPackage paket) {
        return paket.isAnnotatedWith(DomainRing.class)
                || paket.isAnnotatedWith(ApplicationRing.class)
                || paket.isAnnotatedWith(InfrastructureRing.class);
    }
}
